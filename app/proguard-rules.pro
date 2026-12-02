# R8 rules for the release build. The app uses no reflection of its own; the defaults of
# proguard-android-optimize.txt plus the rules shipped in the libraries (Compose, Vico, MaterialKolor) suffice.
# Vendor images are looked up by name (getIdentifier): kept via res/raw/keep.xml, not here.

# Readable stack traces in crash reports from testers (the mapping file is attached to each GitHub release)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
