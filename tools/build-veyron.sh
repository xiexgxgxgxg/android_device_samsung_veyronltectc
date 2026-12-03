#!/bin/bash
# Build environment for the W2017 (veyronltectc) LineageOS 18.1 port.
# Usage: source build-veyron.sh [eng|userdebug]
set +e
TOP=/data/lineage-18.1
export JAVA_HOME=$TOP/prebuilts/jdk/jdk11/linux-x86
export PATH=/data/w2017/tools/bin:$JAVA_HOME/bin:$PATH
export LD_LIBRARY_PATH=/data/w2017/tools/ncurses5/lib/x86_64-linux-gnu:/data/w2017/tools/ncurses5/usr/lib/x86_64-linux-gnu
export MKE2FS_CONFIG=/data/w2017/tools/mke2fs.conf
export CCACHE_DIR=$TOP/.ccache
export CCACHE_EXEC=/usr/bin/ccache
export USE_CCACHE=1
export ANDROID_JACK_VM_ARGS="-Dfile.encoding=UTF-8 -XX:+TieredCompilation -Xmx8G"
cd $TOP
source build/envsetup.sh >/dev/null
lunch lineage_veyronltectc-${1:-eng} >/dev/null
