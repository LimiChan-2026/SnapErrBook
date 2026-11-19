package com.cuotiben.segmentation.fixtures

import com.cuotiben.segmentation.Box
import com.cuotiben.segmentation.OcrLine
import com.cuotiben.segmentation.OcrPage
import com.cuotiben.segmentation.QuestionNumberStyle

/**
 * 一个测试用例页 + 期望结果。T-12 的切题器直接消费。
 */
data class Fixture(
    val id: String,
    val title: String,
    val page: OcrPage,
    val expectedQuestionCount: Int,
    val expectedColumns: Int,
    /** 行号 -> 期望识别出的题号样式（只列题首行）。 */
    val expectedNumberLines: Map<Int, QuestionNumberStyle> = emptyMap(),
)

private const val H = 28f
private const val PAGE_W = 1000
private const val PAGE_H = 1400

private fun ln(text: String, l: Float, t: Float, r: Float): OcrLine =
    OcrLine(text = text, box = Box(l, t, r, t + H), confidence = 0.9f)

object OcrFixtures {

    private fun page(lines: List<OcrLine>) = OcrPage(PAGE_W, PAGE_H, lines, "fixture")

    /** F01 单栏正常：3 题，每题题干 + 一行解答。 */
    val normal = Fixture(
        id = "F01",
        title = "单栏正常",
        page = page(
            listOf(
                ln("1. 计算 2+3 的值", 80f, 100f, 520f),
                ln("解：5", 80f, 140f, 300f),
                ln("2. 计算 7×8 的值", 80f, 220f, 520f),
                ln("答：56", 80f, 260f, 320f),
                ln("3. 求 12÷4 的值", 80f, 340f, 520f),
                ln("答：3", 80f, 380f, 300f),
            ),
        ),
        expectedQuestionCount = 3,
        expectedColumns = 1,
        expectedNumberLines = mapOf(
            0 to QuestionNumberStyle.ARABIC,
            2 to QuestionNumberStyle.ARABIC,
            4 to QuestionNumberStyle.ARABIC,
        ),
    )

    /** F02 双栏：左右各 2 题，同高。 */
    val twoColumn = Fixture(
        id = "F02",
        title = "双栏",
        page = page(
            listOf(
                ln("1. 左栏第一题", 60f, 100f, 460f),
                ln("2. 左栏第二题", 60f, 220f, 460f),
                ln("3. 右栏第一题", 540f, 100f, 940f),
                ln("4. 右栏第二题", 540f, 220f, 940f),
            ),
        ),
        expectedQuestionCount = 4,
        expectedColumns = 2,
        expectedNumberLines = mapOf(
            0 to QuestionNumberStyle.ARABIC,
            1 to QuestionNumberStyle.ARABIC,
            2 to QuestionNumberStyle.ARABIC,
            3 to QuestionNumberStyle.ARABIC,
        ),
    )

    /** F03 无题号：整页一题。 */
    val noNumbers = Fixture(
        id = "F03",
        title = "无题号",
        page = page(
            listOf(
                ln("阅读下面的文字，完成后面的问题", 80f, 120f, 900f),
                ln("春天来了，万物复苏。小草从土里钻出来。", 80f, 180f, 900f),
                ln("请概括这段话的主要内容。", 80f, 240f, 700f),
                ln("要求：不超过 30 字。", 80f, 300f, 600f),
            ),
        ),
        expectedQuestionCount = 1,
        expectedColumns = 1,
    )

    /** F04 页码/页眉：页眉页脚行不得被当作题号。 */
    val pageFurniture = Fixture(
        id = "F04",
        title = "页码页眉",
        page = page(
            listOf(
                ln("2023 年高考数学（全国卷）", 80f, 40f, 700f),
                ln("1. 设集合 A={1,2}", 80f, 120f, 600f),
                ln("2. 已知复数 z=1+i", 80f, 240f, 600f),
                ln("第 3 页 共 8 页", 80f, 1320f, 500f),
            ),
        ),
        expectedQuestionCount = 2,
        expectedColumns = 1,
        expectedNumberLines = mapOf(
            1 to QuestionNumberStyle.ARABIC,
            2 to QuestionNumberStyle.ARABIC,
        ),
    )

    /** F05 跨栏：左栏长题 + 右栏短题，底部整行不得误判。 */
    val crossColumn = Fixture(
        id = "F05",
        title = "跨栏",
        page = page(
            listOf(
                ln("1. 左栏长题第一行", 60f, 100f, 460f),
                ln("第二行继续说明条件", 60f, 150f, 460f),
                ln("2. 右栏一题", 540f, 100f, 940f),
                ln("第二行继续", 540f, 150f, 900f),
                ln("以上所有条件都满足时求结果", 60f, 900f, 940f),
            ),
        ),
        expectedQuestionCount = 2,
        expectedColumns = 2,
        expectedNumberLines = mapOf(
            0 to QuestionNumberStyle.ARABIC,
            2 to QuestionNumberStyle.ARABIC,
        ),
    )

    /** F06 公式行：短行、等号行不得切断题目。 */
    val formulaLines = Fixture(
        id = "F06",
        title = "公式行",
        page = page(
            listOf(
                ln("1. 已知 f(x)=x²+1，求 f(2)", 80f, 100f, 700f),
                ln("f(2)=4+1=5", 200f, 160f, 500f),
                ln("2. 解方程 x²-4=0", 80f, 260f, 700f),
                ln("x=±2", 220f, 320f, 460f),
            ),
        ),
        expectedQuestionCount = 2,
        expectedColumns = 1,
        expectedNumberLines = mapOf(
            0 to QuestionNumberStyle.ARABIC,
            2 to QuestionNumberStyle.ARABIC,
        ),
    )

    /** F07 中文数字题号。 */
    val chineseNumbers = Fixture(
        id = "F07",
        title = "中文数字题号",
        page = page(
            listOf(
                ln("一、填空题", 80f, 100f, 500f),
                ln("二、选择题", 80f, 220f, 500f),
                ln("三、解答题", 80f, 340f, 500f),
            ),
        ),
        expectedQuestionCount = 3,
        expectedColumns = 1,
        expectedNumberLines = mapOf(
            0 to QuestionNumberStyle.CHINESE,
            1 to QuestionNumberStyle.CHINESE,
            2 to QuestionNumberStyle.CHINESE,
        ),
    )

    /** F08 带圈数字题号。 */
    val circledNumbers = Fixture(
        id = "F08",
        title = "带圈题号",
        page = page(
            listOf(
                ln("① 下列词语中加点字读音正确的一项是", 80f, 100f, 900f),
                ln("② 下列句子没有语病的一项是", 80f, 220f, 900f),
                ln("③ 依次填入下面横线处的词语", 80f, 340f, 900f),
            ),
        ),
        expectedQuestionCount = 3,
        expectedColumns = 1,
        expectedNumberLines = mapOf(
            0 to QuestionNumberStyle.CIRCLED,
            1 to QuestionNumberStyle.CIRCLED,
            2 to QuestionNumberStyle.CIRCLED,
        ),
    )

    /** F09 括号题号（全角/半角混合）。 */
    val parenNumbers = Fixture(
        id = "F09",
        title = "括号题号",
        page = page(
            listOf(
                ln("（1）求函数定义域", 80f, 100f, 600f),
                ln("(2) 求函数值域", 80f, 220f, 600f),
                ln("（3）画出图像", 80f, 340f, 600f),
            ),
        ),
        expectedQuestionCount = 3,
        expectedColumns = 1,
        expectedNumberLines = mapOf(
            0 to QuestionNumberStyle.PAREN,
            1 to QuestionNumberStyle.PAREN,
            2 to QuestionNumberStyle.PAREN,
        ),
    )

    /** F10 混合题号 + 干扰行（年份 / 选项 / 第N题）。 */
    val mixed = Fixture(
        id = "F10",
        title = "混合题号与干扰行",
        page = page(
            listOf(
                ln("2024 年模拟卷", 80f, 40f, 500f),
                ln("第1题 单选题", 80f, 120f, 500f),
                ln("A. 选项甲", 100f, 160f, 400f),
                ln("B. 选项乙", 100f, 200f, 400f),
                ln("2. 计算 1+1", 80f, 280f, 500f),
                ln("三、简答题", 80f, 380f, 500f),
                ln("共 3 页", 80f, 1320f, 300f),
            ),
        ),
        expectedQuestionCount = 3,
        expectedColumns = 1,
        expectedNumberLines = mapOf(
            1 to QuestionNumberStyle.DI_NUMBER,
            4 to QuestionNumberStyle.ARABIC,
            5 to QuestionNumberStyle.CHINESE,
        ),
    )

    val all: List<Fixture> = listOf(
        normal,
        twoColumn,
        noNumbers,
        pageFurniture,
        crossColumn,
        formulaLines,
        chineseNumbers,
        circledNumbers,
        parenNumbers,
        mixed,
    )
}
