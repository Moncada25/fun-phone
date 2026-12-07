package com.bookverse.contacts.ktlint

import com.pinterest.ktlint.cli.ruleset.core.api.RuleSetProviderV3
import com.pinterest.ktlint.rule.engine.core.api.RuleProvider
import com.pinterest.ktlint.rule.engine.core.api.RuleSetId

class FunPhoneRuleSetProvider : RuleSetProviderV3(RuleSetId(FUN_PHONE_RULE_SET_ID)) {
    override fun getRuleProviders(): Set<RuleProvider> = funPhoneRuleProviders()
}

fun funPhoneRuleProviders(): Set<RuleProvider> =
    setOf(
        RuleProvider { NoRunBlockingInComposableRule() },
        RuleProvider { LifecycleAwareCollectionRule() },
        RuleProvider { NoDestructiveMigrationRule() },
        RuleProvider { ManualDependencyInjectionRule() },
        RuleProvider { NoAndroidLogRule() },
        RuleProvider { AccentHierarchyRule() },
        RuleProvider { NoHardcodedUiTextRule() },
        RuleProvider { NoCodeCommentsRule() },
        RuleProvider { SharedComponentsRule() },
        RuleProvider { NoFixedFontSizeRule() },
    )
