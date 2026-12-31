This key signs the app so new builds install over old ones. Its password is in `app/build.gradle.kts`, so treat it as a
private-repo convenience only: before making this repo public, delete it, make a new key and keep that one in GitHub
Actions secrets. (Installed copies then need one uninstall and reinstall.)
