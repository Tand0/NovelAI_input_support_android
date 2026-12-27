#!/bin/bash
# ストア用の画像を作り直す (Git Bash で、このフォルダをカレントにして動かす)
C="/c/Program Files/Google/Chrome/Application/chrome.exe"; H="file:///$(pwd -W)"; T="$(mktemp -d)"
r() { "$C" --headless=new --disable-gpu --hide-scrollbars --allow-file-access-from-files --user-data-dir="$(cygpath -m "$T")" --window-size=$1 --screenshot="$(cygpath -m "$PWD/..")/$2" "$H/$3" 2>/dev/null; }
i=0; for n in 1_ツリーで整理 2_プロンプトを作成 3_画像を見る 4_画像と音楽 5_メモ; do r 1080,1920 "スクリーンショット_$n.png" "shot.html?$i"; i=$((i+1)); done
i=0; for n in 1_tree 2_prompt 3_image 4_folders 5_memo; do r 1080,1920 "英語スクリーンショット_$n.png" "shot.html?${i}en"; i=$((i+1)); done
r 1024,500 横長画像_日本語.png "feature.html?ja"; r 1024,500 横長画像_英語.png "feature.html?en"
r 512,512 アイコン_512x512.png icon.html
rm -rf "$T"
