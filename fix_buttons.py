import glob
import re

for file in glob.glob('app/src/production/kotlin/com/example/myapplication/session/AppLocalization*.kt'):
    with open(file, 'r', encoding='utf-8') as f:
        content = f.read()

    # Replace the rocket prefix in lumi_btn_launch_fmt
    # Example: " %s (이동하기)" -> "%s (이동하기)"
    new_content = re.sub(r'("lumi_btn_launch_fmt"\s+to\s+")[^\s%]+(\s+)', r'\1', content)

    if new_content != content:
        with open(file, 'w', encoding='utf-8') as f:
            f.write(new_content)
        print(f"Updated {file}")
    else:
        print(f"No change for {file}")
