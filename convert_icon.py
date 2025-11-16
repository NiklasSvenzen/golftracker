#!/usr/bin/env python3
"""
Convert icon14.svg to Android launcher icons at all required densities
Requires: pip install cairosvg pillow
"""

import os
from pathlib import Path

try:
    import cairosvg
    from PIL import Image
    import io
except ImportError:
    print("ERROR: Required packages not installed!")
    print("Please run: pip install cairosvg pillow")
    exit(1)

# Android icon densities and sizes
DENSITIES = {
    'mdpi': 48,
    'hdpi': 72,
    'xhdpi': 96,
    'xxhdpi': 144,
    'xxxhdpi': 192,
}

def convert_svg_to_png(svg_path, output_path, size):
    """Convert SVG to PNG at specified size"""
    print(f"Converting to {size}x{size}px: {output_path}")

    # Convert SVG to PNG
    png_data = cairosvg.svg2png(
        url=str(svg_path),
        output_width=size,
        output_height=size
    )

    # Save PNG
    with open(output_path, 'wb') as f:
        f.write(png_data)

def main():
    # Paths
    script_dir = Path(__file__).parent
    svg_file = script_dir / 'assets' / 'icon14.svg'

    if not svg_file.exists():
        print(f"ERROR: SVG file not found: {svg_file}")
        exit(1)

    print(f"Converting {svg_file}...")
    print()

    # Convert for each density
    for density, size in DENSITIES.items():
        # Create mipmap directory
        mipmap_dir = script_dir / 'app' / 'src' / 'main' / 'res' / f'mipmap-{density}'
        mipmap_dir.mkdir(parents=True, exist_ok=True)

        # Convert icon
        output_file = mipmap_dir / 'ic_launcher.png'
        convert_svg_to_png(svg_file, output_file, size)

        # Also create round icon (same as regular for now)
        output_file_round = mipmap_dir / 'ic_launcher_round.png'
        convert_svg_to_png(svg_file, output_file_round, size)

    print()
    print("✓ All icons generated successfully!")
    print()
    print("Next steps:")
    print("1. Update AndroidManifest.xml to use @mipmap/ic_launcher")
    print("2. Rebuild your app")

if __name__ == '__main__':
    main()
