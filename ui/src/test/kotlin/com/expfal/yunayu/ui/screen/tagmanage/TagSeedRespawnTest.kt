package com.expfal.yunayu.ui.screen.tagmanage

import com.expfal.yunayu.domain.model.ExpenseSeedTags
import com.expfal.yunayu.domain.model.IncomeTags
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** [respawnsOnColdStart] 纯函数的 JVM 单元测试。 */
class TagSeedRespawnTest {

    @Test
    fun `income seed sub tags respawn under income root`() {
        IncomeTags.INCOME_SEED_SUB_TAGS.forEach { tagName ->
            assertTrue(
                respawnsOnColdStart(IncomeTags.INCOME_ROOT_NAME, tagName),
                "Expected income seed '$tagName' to respawn",
            )
        }
    }

    @Test
    fun `ensured life children respawn under life root`() {
        assertTrue(respawnsOnColdStart(ExpenseSeedTags.LIFE_ROOT_NAME, ExpenseSeedTags.TAG_STOCKPILE))
        assertTrue(respawnsOnColdStart(ExpenseSeedTags.LIFE_ROOT_NAME, ExpenseSeedTags.TAG_DINING_OUT))
        assertTrue(respawnsOnColdStart(ExpenseSeedTags.LIFE_ROOT_NAME, ExpenseSeedTags.TAG_BUSINESS_STOCK))
    }

    @Test
    fun `other initial seed tags do not respawn on cold start`() {
        assertFalse(respawnsOnColdStart(ExpenseSeedTags.LIFE_ROOT_NAME, "饮品零食"))
        assertFalse(respawnsOnColdStart(ExpenseSeedTags.STUDY_ROOT_NAME, "学习资料"))
        assertFalse(respawnsOnColdStart(ExpenseSeedTags.FUN_ROOT_NAME, "游戏影音"))
    }

    @Test
    fun `custom names or mismatched roots do not respawn`() {
        assertFalse(respawnsOnColdStart(IncomeTags.INCOME_ROOT_NAME, "自定义收入"))
        assertFalse(respawnsOnColdStart(ExpenseSeedTags.STUDY_ROOT_NAME, ExpenseSeedTags.TAG_DINING_OUT))
        assertFalse(respawnsOnColdStart(ExpenseSeedTags.FUN_ROOT_NAME, IncomeTags.LIVING_ALLOWANCE_TAG))
    }
}
