# Icon Setup Guide

Your app icon (`assets/icon14.svg`) is ready! Here are 3 ways to convert it to Android launcher icons:

## Option 1: Python Script (Recommended if you have Python)

1. **Install required packages:**
   ```bash
   pip install cairosvg pillow
   ```

2. **Run the converter:**
   ```bash
   python convert_icon.py
   ```

3. **Done!** Icons will be created in all `mipmap-*` folders.

## Option 2: Online Converter (Easiest)

1. **Go to**: https://romannurik.github.io/AndroidAssetStudio/icons-launcher.html

2. **Upload `assets/icon14.svg`**

3. **Click "Download"** to get all icon sizes

4. **Extract the zip** and copy to your project:
   - Copy contents to `app/src/main/res/`
   - Replaces all `mipmap-*/ic_launcher.png` files

## Option 3: Manual with Image Editor

If you have Inkscape, GIMP, or Photoshop:

**Export the SVG at these sizes:**
- **mdpi**: 48x48 → `app/src/main/res/mipmap-mdpi/ic_launcher.png`
- **hdpi**: 72x72 → `app/src/main/res/mipmap-hdpi/ic_launcher.png`
- **xhdpi**: 96x96 → `app/src/main/res/mipmap-xhdpi/ic_launcher.png`
- **xxhdpi**: 144x144 → `app/src/main/res/mipmap-xxhdpi/ic_launcher.png`
- **xxxhdpi**: 192x192 → `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png`

**Also create `ic_launcher_round.png`** (same image, copy it with the round name)

## After Converting Icons

Update the manifest (already done below)!

The icon references in `AndroidManifest.xml` should point to `@mipmap/ic_launcher`

## What the Icon Shows

Your icon features:
- 🏌️ Golfer in follow-through position
- 🎯 Ball trajectory with data points
- 📊 Analysis metrics bars
- ⛳ Golf ball with dimples and velocity indicators
- 🟢 Green gradient background representing a golf course

Perfect for a golf swing tracking app!
