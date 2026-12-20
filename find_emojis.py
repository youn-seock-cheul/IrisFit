import re
import glob

def find_emojis(text):
    # Match any character that is not standard ASCII, Korean, or common punctuation
    return set(re.findall(r'[^\w\s\x00-\x7F가-힣ㄱ-ㅎㅏ-ㅣ!"#$%&\'()*+,\-./:;<=>?@\[\]^_`{|}~·「」→❓✓🚀💡]', text))

for file in glob.glob('app/src/**/*.kt', recursive=True):
    with open(file, 'r', encoding='utf-8', errors='ignore') as f:
        text = f.read()
        emojis = find_emojis(text)
        if emojis:
            print(f"{file}: {''.join(emojis)}")
