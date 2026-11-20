package com.usmankaissermoghal.earshot.core.intelligence

// ArchUnit refuses to evaluate a rule over a package with no classes, which would let an empty
// package pass its direction test by saying nothing. This marker keeps the package scannable until
// it holds its first real type; delete it then.
internal object IntelligencePackage
