package kekmech.ru.feature_app_update_impl.domain.models

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe

internal class AppVersionTest : BehaviorSpec({

    Given("Version strings with missing segments") {
        When("Only major is provided") {
            Then("Minor and build default to zero") {
                AppVersion("1").shouldBe(AppVersion(1, 0, 0))
            }
        }
        When("Major and minor are provided") {
            Then("Build defaults to zero instead of repeating minor") {
                AppVersion("1.2").shouldBe(AppVersion(1, 2, 0))
            }
        }
    }

    Given("Full and prefixed version strings") {
        When("Full semver is provided") {
            Then("All three segments are parsed") {
                AppVersion("1.0.0").shouldBe(AppVersion(1, 0, 0))
            }
        }
        When("Leading v prefix is provided") {
            Then("Lowercase and uppercase prefixes are stripped cleanly") {
                AppVersion("v0.5.6").shouldBe(AppVersion(0, 5, 6))
                AppVersion("V0.5.6").shouldBe(AppVersion(0, 5, 6))
            }
        }
        When("Pre-release or build metadata or whitespace is present") {
            Then("Only the leading numeric version triple is used") {
                AppVersion("1.2.3-beta.4").shouldBe(AppVersion(1, 2, 3))
                AppVersion("  v2.10.3+build.1  ").shouldBe(AppVersion(2, 10, 3))
                AppVersion("1.2.3.4").shouldBe(AppVersion(1, 2, 3))
            }
        }
    }

    Given("Invalid or empty version strings") {
        When("Parsed into AppVersion") {
            Then("All fall back to zero version") {
                listOf(
                    "",
                    "   ",
                    "abc",
                    "v",
                    "...",
                    "-1.2.3",
                    "vv1.2.3",
                    ".1.2",
                    "999999999999.0.0",
                ).forEach { raw ->
                    AppVersion(raw).shouldBe(AppVersion(0, 0, 0))
                }
            }
        }
    }

    Given("Parsed versions to compare and sort") {
        Then("Short versions equal zero-padded equivalents") {
            AppVersion("1").compareTo(AppVersion("1.0.0")).shouldBe(0)
            AppVersion("1.2").compareTo(AppVersion("1.2.0")).shouldBe(0)
            AppVersion("v0.5.6").compareTo(AppVersion("0.5.6")).shouldBe(0)
        }
        Then("Ordering compares major then minor then build numerically") {
            AppVersion("0.5.6").shouldBeLessThan(AppVersion("0.5.10"))
            AppVersion("1.2.0").shouldBeLessThan(AppVersion("1.2.1"))
            AppVersion("1.2.9").shouldBeLessThan(AppVersion("1.3.0"))
            AppVersion("1.9.9").shouldBeLessThan(AppVersion("2.0.0"))
            AppVersion("2.0.0").shouldBeGreaterThan(AppVersion("1.9.9"))
        }
        Then("Sorting arranges versions in ascending semantic order") {
            val versions = listOf(
                AppVersion("2.0"),
                AppVersion("v0.5.10"),
                AppVersion("1"),
                AppVersion("1.2"),
                AppVersion("0.5.6"),
                AppVersion("1.2.1"),
            )
            versions.sorted().shouldContainExactly(
                AppVersion(0, 5, 6),
                AppVersion(0, 5, 10),
                AppVersion(1, 0, 0),
                AppVersion(1, 2, 0),
                AppVersion(1, 2, 1),
                AppVersion(2, 0, 0),
            )
        }
    }
})
