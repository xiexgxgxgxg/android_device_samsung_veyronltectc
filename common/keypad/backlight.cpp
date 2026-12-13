#include <errno.h>
#include <fcntl.h>
#include <linux/input.h>
#include <poll.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <unistd.h>

#include <chrono>

namespace {
constexpr char kDisplayLight[] = "/sys/devices/soc/900000.qcom,mdss_mdp/900000.qcom,mdss_mdp:qcom,mdss_fb_primary/leds/lcd-backlight/brightness";
constexpr auto kTimeout = std::chrono::seconds(5);
constexpr auto kLidWakeGrace = std::chrono::milliseconds(750);
using Clock = std::chrono::steady_clock;

int openInput(const char* const* names, size_t nameCount) {
    while (true) {
        for (int index = 0; index < 32; ++index) {
            char path[32];
            snprintf(path, sizeof(path), "/dev/input/event%d", index);
            const int fd = open(path, O_RDONLY | O_NONBLOCK | O_CLOEXEC);
            if (fd < 0) continue;
            char deviceName[96] = {};
            if (ioctl(fd, EVIOCGNAME(sizeof(deviceName) - 1), deviceName) >= 0) {
                for (size_t nameIndex = 0; nameIndex < nameCount; ++nameIndex) {
                    if (strcmp(names[nameIndex], deviceName) == 0) {
                        return fd;
                    }
                }
            }
            close(fd);
        }
        usleep(500000);
    }
}

int openLight(const char* const* paths, size_t pathCount) {
    while (true) {
        for (size_t index = 0; index < pathCount; ++index) {
            const int fd = open(paths[index], O_WRONLY | O_CLOEXEC);
            if (fd >= 0) return fd;
        }
        usleep(500000);
    }
}

int openDisplay(const char* path) {
    while (true) {
        const int fd = open(path, O_RDONLY | O_CLOEXEC);
        if (fd >= 0) return fd;
        usleep(500000);
    }
}

bool displayOn(int fd) {
    char value[16] = {};
    return pread(fd, value, sizeof(value) - 1, 0) > 0 && strtol(value, nullptr, 10) > 0;
}

bool setLight(int fd, bool on) {
    return lseek(fd, 0, SEEK_SET) == 0 && write(fd, on ? "1\n" : "0\n", 2) == 2;
}
}  // namespace

int main() {
    const char* keypadNames[] = {
            "veyronlte_3x4-keypad", "veyronltectc_3x4-keypad", "sec_keypad"};
    const char* hallNames[] = {"folder_hall", "folder-hall", "hall"};
    const char* ledPaths[] = {
            "/sys/devices/virtual/sec/sec_keypad/brightness",
            "/sys/class/sec/sec_keypad/brightness"};
    pollfd inputs[] = {{openInput(keypadNames, sizeof(keypadNames) / sizeof(keypadNames[0])), POLLIN, 0},
                       {openInput(hallNames, sizeof(hallNames) / sizeof(hallNames[0])), POLLIN, 0}};
    const int led = openLight(ledPaths, sizeof(ledPaths) / sizeof(ledPaths[0]));
    const int display = openDisplay(kDisplayLight);
    if (inputs[0].fd < 0 || inputs[1].fd < 0 || led < 0 || display < 0) return 1;

    unsigned char switches[(SW_MAX / 8) + 1] = {};
    if (ioctl(inputs[1].fd, EVIOCGSW(sizeof(switches)), switches) < 0) return 1;
    bool lidOpen = (switches[SW_LID / 8] & (1U << (SW_LID % 8))) == 0;
    if (!setLight(led, false)) return 1;
    bool lit = false;
    Clock::time_point expiry{};
    Clock::time_point waitForDisplayUntil{};

    while (true) {
        // The display only needs polling while a light pulse is in progress.
        const int ready = poll(inputs, 2, lit ? 100 : -1);
        if (ready < 0 && errno != EINTR) return 1;
        if ((inputs[0].revents | inputs[1].revents) & (POLLERR | POLLHUP | POLLNVAL)) return 1;
        const auto now = Clock::now();
        bool requested = false;
        input_event event;
        while (read(inputs[1].fd, &event, sizeof(event)) == sizeof(event)) {
            if (event.type != EV_SW || event.code != SW_LID) continue;
            lidOpen = event.value == 0;
            waitForDisplayUntil = lidOpen ? now + kLidWakeGrace : Clock::time_point{};
            requested = lidOpen;
        }
        while (read(inputs[0].fd, &event, sizeof(event)) == sizeof(event)) {
            if (event.type == EV_KEY && event.value == 1 && lidOpen && displayOn(display)) {
                requested = true;
            }
        }
        // The kernel owns the safety timer. Track the deadline here as well so
        // the helper can switch off immediately when the lid or screen closes.
        if (requested) {
            if (!setLight(led, true)) return 1;
            lit = true;
            expiry = now + kTimeout;
        }
        if (lit && (now >= expiry || !lidOpen ||
                    (now >= waitForDisplayUntil && !displayOn(display)))) {
            if (!setLight(led, false)) return 1;
            lit = false;
        }
    }
}
