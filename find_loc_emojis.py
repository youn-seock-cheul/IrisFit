import glob
import re

for file in glob.glob('app/src/production/kotlin/com/example/myapplication/session/AppLocalization*.kt'):
    with open(file, 'r', encoding='utf-8', errors='ignore') as f:
        text = f.read()
        emojis = set(re.findall(r'[^\w\s\x00-\x7F가-힣ㄱ-ㅎㅏ-ㅣa-zA-Z0-9!"#$%&\'()*+,\-./:;<=>?@\[\]^_`{|}~·「」→❓✓🚀💡é]', text))
        if emojis:
            print(f"{file}: {''.join(emojis)}")
