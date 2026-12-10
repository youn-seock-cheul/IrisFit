import os
import zipfile

root_dir = r"C:\Users\youns\AndroidStudioProjects\IrisFit_LabA"
apk_path = os.path.join(root_dir, "app", "build", "outputs", "apk", "release", "app-release.apk")

if os.path.exists(apk_path):
    with zipfile.ZipFile(apk_path, 'r') as z:
        dex_data = z.read("classes.dex")

        target_classes = [
            b"TrainingSetupCard",
            b"SmoothPursuitGameScreen",
            b"CheerCard1Snowman",
            b"WellnessHome",
            b"IrisBuddyFloatingView"
        ]

        print("=== DEX CLASS STRING SEARCH RESULTS ===")
        for cls in target_classes:
            found = cls in dex_data
            print(f"Class '{cls.decode()}' in classes.dex: {found}")
