// Shared build behavior lives in build-logic convention plugins.
// Each module declares the plugins it needs.

plugins {
    id("branchly.git-setup")
    id("branchly.test-summary")
}
