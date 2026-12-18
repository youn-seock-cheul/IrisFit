import zipfile
import subprocess

z = zipfile.ZipFile('task/pm/IrisFit_WorkoutCompletion_Step3_Implementation.zip', 'r')
zip_files = set(z.namelist())

status_out = subprocess.check_output(['git', 'status', '--porcelain=v1', '-uall']).decode('utf-8')
modified_src = [line[3:].strip() for line in status_out.splitlines() if line.startswith(' M app/src') or line.startswith('M  app/src')]

print("--- Modified Source Files in Git ---")
for f in modified_src:
    print(f)

print("\n--- Files inside ZIP src/ and test/ ---")
for f in sorted(zip_files):
    if f.startswith('src/') or f.startswith('test/') or f.startswith('androidTest/'):
        print(f)
