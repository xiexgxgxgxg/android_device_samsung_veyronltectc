#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <dlfcn.h>

typedef int (*parse_t)(const void *, int, int, void *);
typedef void *(*ani_t)(const void *, int, int, void *);
typedef int (*frame_t)(void *, void *);

int main(int argc, char **argv) {
    if (argc < 3) { fprintf(stderr, "usage: %s in.qmg out.ppm\n", argv[0]); return 2; }
    void *h = dlopen("/data/local/tmp/libQmageDecoder.so", RTLD_NOW);
    if (!h) { fprintf(stderr, "dlopen: %s\n", dlerror()); return 3; }
    parse_t parse = (parse_t) dlsym(h, "QmageDecParseHeader");
    ani_t create = (ani_t) dlsym(h, "QmageDecCreateAniInfo");
    frame_t decode = (frame_t) dlsym(h, "QmageDecodeAniFrame");
    if (!parse || !create || !decode) { fprintf(stderr, "dlsym missing\n"); return 4; }

    FILE *f = fopen(argv[1], "rb");
    if (!f) { perror("open"); return 5; }
    fseek(f, 0, SEEK_END); long n = ftell(f); fseek(f, 0, SEEK_SET);
    unsigned char *buf = malloc(n);
    if (fread(buf, 1, n, f) != (size_t) n) { fprintf(stderr, "short read\n"); return 6; }
    fclose(f);

    typedef int (*vc_t)(const void *, int);
    typedef int (*gi_t)(const void *, int, void *);
    vc_t vc = (vc_t) dlsym(h, "QmageDecCommon_VersionCheck");
    gi_t qgi = (gi_t) dlsym(h, "QmageDecCommon_QGetDecoderInfo");
    gi_t gi = (gi_t) dlsym(h, "QmageDecCommon_GetDecoderInfo");
    if (vc) fprintf(stderr, "VersionCheck=%d\n", vc(buf, (int) n));
    unsigned char info[0x200];
    if (qgi) { memset(info, 0, sizeof info); int x = qgi(buf, (int) n, info);
        fprintf(stderr, "QGetDecoderInfo=%d %d %d %d\n", x, *(int*)info, *(int*)(info+4), *(int*)(info+8)); }
    if (gi) { memset(info, 0, sizeof info); int x = gi(buf, (int) n, info);
        fprintf(stderr, "GetDecoderInfo=%d %d %d %d\n", x, *(int*)info, *(int*)(info+4), *(int*)(info+8)); }
    unsigned char obj[0x80];
    int r = 0;
    for (int t = 0; t < 3; t++) {
        memset(obj, 0, sizeof obj);
        *(long *) obj = n;
        *(void **) (obj + 0x58) = buf;
        r = parse(buf, t, (int) n, obj + 8);
        fprintf(stderr, "type=%d parse=%d w=%d h=%d\n", t, r,
                *(int *) (obj + 12), *(int *) (obj + 16));
        if (r) break;
    }
    int w = *(int *) (obj + 12), hgt = *(int *) (obj + 16);
    if (w <= 0 || hgt <= 0 || w > 4096 || hgt > 4096) { fprintf(stderr, "bad size\n"); return 7; }
    void *ani = create(buf, 1, (int) n, obj + 8);
    fprintf(stderr, "ani=%p\n", ani);
    if (!ani) return 8;

    unsigned char *out = calloc(1, (size_t) w * hgt * 4);
    int fr = decode(ani, out);
    fprintf(stderr, "frame=%d\n", fr);
    if (fr < 0) return 9;

    FILE *o = fopen(argv[2], "wb");
    fprintf(o, "P6\n%d %d\n255\n", w, hgt);
    for (int i = 0; i < w * hgt; i++) {
        fputc(out[i * 4 + 0], o);
        fputc(out[i * 4 + 1], o);
        fputc(out[i * 4 + 2], o);
    }
    fclose(o);
    fprintf(stderr, "wrote %s (%dx%d)\n", argv[2], w, hgt);
    return 0;
}
