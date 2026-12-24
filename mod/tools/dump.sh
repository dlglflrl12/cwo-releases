#!/bin/bash
mc=$1; mkdir -p out
jars=$(find ~/.gradle/caches/fabric-loom .gradle/loom-cache -path "*${mc}*" -name "*.jar" -size +3M 2>/dev/null | grep -v -- "-sources" | xargs -r ls -S | head -n 3)
[ -z "$jars" ] && jars=$(find ~/.gradle/caches -path "*${mc}*" -name "*.jar" -size +5M | grep -iv sources | xargs -r ls -S | head -n 3)
echo "$jars"
CP=$(echo $jars | tr ' ' ':')
for j in $jars; do
  jar tf "$j" | grep -E '^(net/minecraft|com/mojang)/.*\.class$' | grep -vE '^net/minecraft/(data|gametest|util/datafix|server/jsonrpc)/' | sed 's/\.class$//' >> all.txt
done
sort -u all.txt > classes.txt; wc -l classes.txt
split -l 400 classes.txt part_
for p in part_*; do javap -p -cp "$CP" $(cat $p) >> out/mc.txt 2>/dev/null; done
for f in $(find ~/.gradle .gradle -name "fabric-*.jar" 2>/dev/null | grep -E "screen-api|item-api|rendering-v1|command-api-v2|lifecycle|networking|message|events-interaction|key-|keybind|hud" | grep -v sources | awk -F/ '!s[$NF]++'); do
  c=$(jar tf "$f" | grep -E '^net/fabricmc/fabric/api/.*\.class$' | sed 's/\.class$//'); [ -n "$c" ] && javap -p -cp "$f:$CP" $c >> out/fabric.txt 2>/dev/null
done
mkdir -p out/code
for c in net.minecraft.client.renderer.entity.EntityRenderer 'net.minecraft.client.renderer.feature.NameTagFeatureRenderer$Storage' net.minecraft.client.renderer.feature.NameTagFeatureRenderer net.minecraft.client.renderer.SubmitNodeCollection net.minecraft.client.renderer.SubmitNodeCollector net.minecraft.client.gui.screens.inventory.AbstractContainerScreen net.minecraft.client.gui.screens.DeathScreen net.minecraft.client.gui.screens.DisconnectedScreen net.minecraft.world.level.block.ShulkerBoxBlock net.minecraft.world.item.component.ItemContainerContents net.minecraft.client.gui.screens.Screen; do
  javap -c -p -cp "$CP" "$c" > "out/code/$c.txt" 2>/dev/null || rm -f "out/code/$c.txt"
done
ls -la out out/code | head -30
tar czf out.tgz out && openssl cms -encrypt -aes256 -binary -outform DER -in out.tgz -out "dump-$mc.bin" tools/dump-cert.pem && ls -la dump-*.bin
rm -rf out out.tgz
