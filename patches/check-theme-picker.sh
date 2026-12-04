#!/bin/bash
set -euo pipefail

if [[ $# != 2 ]]; then
    echo "Usage: $0 <host tool directory> <ThemePicker.apk>" >&2
    exit 2
fi

tools=$1
apk=$2
view=com.android.wallpaper.widget.PreviewImageView
layouts=(wallpaper_preview_card theme_preview_card grid_preview_card clock_preview_card)

for layout in "${layouts[@]}"; do
    "$tools/aapt2" dump xmltree --file "res/layout/$layout.xml" "$apk" |
        awk -v view="$view" '$1 == "E:" && $2 == view { found = 1 } END { exit !found }'
done

# XML inflation needs both the class and its public (Context, AttributeSet) constructor.
"$tools/dexdump" "$apk" | awk -F "'" '
    /Class descriptor/ {
        target = ($2 == "Lcom/android/wallpaper/widget/PreviewImageView;")
    }
    target && /name[[:space:]]*:/ { constructor = ($2 == "<init>") }
    target && constructor && /type[[:space:]]*:/ {
        signature = ($2 == "(Landroid/content/Context;Landroid/util/AttributeSet;)V")
    }
    target && constructor && signature && /access[[:space:]]*:/ && /PUBLIC/ { found = 1 }
    END { exit !found }
' || { echo "ThemePicker is missing the public XML constructor for $view" >&2; exit 1; }
echo "ThemePicker: all four preview layouts and their XML constructor verified."
