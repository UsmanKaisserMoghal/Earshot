# R8 rules for Earshot. Empty on purpose.
#
# Compose, AndroidX and kotlinx-serialization ship their own consumer rules. A keep rule added here
# must say which later work package needs it and why, for example reflection in a rule-pack loader
# or a JNI entry point in SQLCipher, otherwise it quietly defeats the size budget (hard rule 10).
