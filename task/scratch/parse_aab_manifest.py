import zipfile

aab_path = r"C:\Users\youns\AndroidStudioProjects/IrisFit_LabA/app/build/outputs/bundle/release/app-release.aab"

with zipfile.ZipFile(aab_path, 'r') as z:
    manifest_bytes = z.read("base/manifest/AndroidManifest.xml")

print(f"Manifest bytes length in AAB: {len(manifest_bytes)}")
# Check package name and version strings in bytes
print(f"Contains 'com.eyeoverlay.app': {'com.eyeoverlay.app'.encode('utf-8') in manifest_bytes}")
print(f"Contains '26112920': {'26112920'.encode('utf-8') in manifest_bytes}")
print(f"Contains '1.0.0': {'1.0.0'.encode('utf-8') in manifest_bytes}")
