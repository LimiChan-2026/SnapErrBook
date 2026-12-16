# -*- coding: utf-8 -*-
"""生成各学科单题图片（合成，无版权问题），一张图一道题，输出到 docs/case。

用法：python scripts/gen_cases.py
依赖：Pillow、numpy（仅开发机使用，不进 App）。
"""
from __future__ import annotations

import json
import math
import random
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "case"
FONT_DIR = Path("C:/Windows/Fonts")

FONTS = {
    "song": FONT_DIR / "msyh.ttc",
    "hei": FONT_DIR / "msyh.ttc",
    "kai": FONT_DIR / "simkai.ttf",
    "fang": FONT_DIR / "msyh.ttc",
    "hand": FONT_DIR / "STKAITI.TTF",
}
# 下标/上标等符号主字体缺失时回退到 Cambria（数学符号最全）
FALLBACK_FONT = FONT_DIR / "cambria.ttc"
_NOTDEF: dict[tuple[str, int], bytes] = {}


def _mask(fnt, ch: str) -> bytes:
    im = Image.new("L", (96, 96), 0)
    ImageDraw.Draw(im).text((4, 4), ch, font=fnt, fill=255)
    return im.tobytes()


def _is_notdef(fnt, ch: str) -> bool:
    key = (fnt.path, fnt.size)
    if key not in _NOTDEF:
        _NOTDEF[key] = _mask(fnt, "")
    return _mask(fnt, ch) == _NOTDEF[key]


def draw_text(draw: ImageDraw.ImageDraw, xy, text: str, fnt, fill) -> float:
    """逐字符绘制，主字体缺字时用回退字体。返回绘制后的 x 偏移。"""
    x, y = xy
    size = fnt.size
    fb = font("fallback", size) if fnt.path != str(FALLBACK_FONT) else fnt
    for ch in text:
        f = fb if _is_notdef(fnt, ch) else fnt
        draw.text((x, y), ch, font=f, fill=fill)
        x += f.getlength(ch)
    return x - xy[0]

W, H = 1200, 1600  # 长边 1600，与 App 的 MAX_EDGE 一致


def font(style: str, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONTS.get(style, FALLBACK_FONT)), size)


# 每道题：id、学科、知识点、题干（逐行）、答案、可选附注（手写批注/页眉等）
CASES = [
    # ---------------- 语文 ----------------
    dict(id="yw-01", subject="语文", topic="古诗文默写", font="kai", lines=[
        "1. 补写出下列句子中的空缺部分。",
        "（1）《蜀道难》中“____________，____________”两句，运用夸张手法极言蜀道之高险，",
        "连善飞之鸟、善攀之猿都为之发愁。",
        "（2）《岳阳楼记》中“____________，____________”两句，描写了鸟儿盘旋、鱼儿畅游的景象。",
    ], answer="（1）黄鹤之飞尚不得过，猿猱欲度愁攀援（2）沙鸥翔集，锦鳞游泳"),
    dict(id="yw-02", subject="语文", topic="文言文阅读", font="song", lines=[
        "2. 阅读下面的文言文，完成后面的题目。",
        "   陈涉少时，尝与人佣耕，辍耕之垄上，怅恨久之，曰：“苟富贵，无相忘。”佣者笑而应曰：",
        "“若为佣耕，何富贵也？”陈涉太息曰：“嗟乎！燕雀安知鸿鹄之志哉！”",
        "   把文中画线的句子翻译成现代汉语：燕雀安知鸿鹄之志哉！",
    ], answer="燕雀怎么知道鸿鹄的志向呢！", note="hand"),
    dict(id="yw-03", subject="语文", topic="成语运用", font="hei", lines=[
        "3. 下列各句中，加点成语使用恰当的一项是（  ）",
        "A. 这幅画出自年轻画家之手，画中山水气象万千，令人叹为观止。",
        "B. 他平时粗心大意，这次考试却一字不差地默写出了全文，真是首当其冲。",
        "C. 面对困难，我们要首当其冲，勇敢地承担起自己的责任。",
        "D. 运动会上，同学们不耻下问，互相帮助，取得了优异的成绩。",
    ], answer="A"),
    dict(id="yw-04", subject="语文", topic="现代文阅读", font="song", lines=[
        "4. 阅读下面的文字，完成后面的问题。",
        "   故乡的园子，在记忆里总是绿的。春天，榆树梅先开，接着是喇叭花、黄瓜花……",
        "花开了，就像睡醒了似的；鸟飞了，就像在天上逛似的；虫子叫了，就像在说话似的。",
        "   问题：作者写“花开了，就像睡醒了似的”，运用了什么修辞手法？有什么表达效果？",
    ], answer="拟人、排比，写出园子充满生机，表达作者对园子的喜爱与自由自在的怀念", paper="ruled"),

    # ---------------- 数学 ----------------
    dict(id="sx-01", subject="数学", topic="二次函数", font="song", lines=[
        "5. 已知二次函数 f(x) = ax² + bx + c（a ≠ 0）的图象经过点 A(−1, 0)、B(3, 0)、C(0, −3)。",
        "（1）求这个二次函数的解析式；",
        "（2）当 x 取何值时，y 随 x 的增大而减小？并求出函数的最大值或最小值。",
    ], answer="（1）f(x) = x² − 2x − 3（2）x<1 时递减，最小值 −4", paper="grid", note="hand"),
    dict(id="sx-02", subject="数学", topic="三角函数", font="song", lines=[
        "6. 在△ABC 中，角 A、B、C 所对的边分别为 a、b、c，已知 a = 2，b = 3，C = 60°。",
        "（1）求边 c 的长；",
        "（2）求 sin A 的值。",
    ], answer="（1）c = √7（2）sin A = √21/7", paper="grid"),
    dict(id="sx-03", subject="数学", topic="数列", font="hei", lines=[
        "7. 已知等差数列 {aₙ} 的前 n 项和为 Sₙ，且 a₃ = 7，S₄ = 24。",
        "（1）求数列 {aₙ} 的通项公式；",
        "（2）设 bₙ = 1/(aₙaₙ₊₁)，求数列 {bₙ} 的前 n 项和 Tₙ。",
    ], answer="（1）aₙ = 2n + 1（2）Tₙ = n/(3(2n+3))", paper="grid"),
    dict(id="sx-04", subject="数学", topic="立体几何", font="song", lines=[
        "8. 如图，在正方体 ABCD−A₁B₁C₁D₁ 中，棱长为 2，E 为 DD₁ 的中点。",
        "（1）证明：BD ⊥ 平面 ACC₁A₁；",
        "（2）求三棱锥 E−ABC 的体积。",
    ], answer="（1）略（2）V = 4/3", paper="grid", note="figure"),

    # ---------------- 英语 ----------------
    dict(id="yy-01", subject="英语", topic="单项选择", font="song", lines=[
        "9. — Have you finished your homework, Tom?",
        "   — Not yet. I _____ it right now. It will take me another twenty minutes.",
        "   A. do          B. did          C. am doing          D. have done",
    ], answer="C"),
    dict(id="yy-02", subject="英语", topic="完形填空", font="song", lines=[
        "10. 阅读下面短文，从每题所给的 A、B、C、D 四个选项中选出可以填入空白处的最佳选项。",
        "    Last summer, I volunteered at a local hospital. At first I was nervous, but the nurses",
        "there were so kind that I soon felt  11  . One day, an old man thanked me with a big",
        "smile, and I realized that helping others could bring me real  12  .",
        "11. A. lonely     B. comfortable     C. bored     D. tired",
        "12. A. happiness  B. trouble         C. luck       D. money",
    ], answer="11. B  12. A"),
    dict(id="yy-03", subject="英语", topic="阅读理解", font="hei", lines=[
        "13. What is the main idea of the passage?",
        "    A. Recycling is the best way to protect the environment.",
        "    B. People should stop using plastic bags immediately.",
        "    C. Small daily actions can make a difference to the environment.",
        "    D. Governments should pay for environmental protection.",
    ], answer="C", note="hand"),
    dict(id="yy-04", subject="英语", topic="书面表达", font="song", lines=[
        "14. 书面表达（满分 25 分）",
        "    假设你是李华，你的英国朋友 Peter 对中国传统文化感兴趣。请根据以下提示，给他写一封",
        "电子邮件，介绍中国的传统节日——春节。内容包括：",
        "    1. 春节的时间；2. 春节的主要活动（贴春联、吃年夜饭、拜年等）；3. 邀请他来中国过年。",
        "    注意：1. 词数 100 左右；2. 可以适当增加细节，以使行文连贯。",
    ], answer="略（范文）"),

    # ---------------- 物理 ----------------
    dict(id="wl-01", subject="物理", topic="匀变速直线运动", font="song", lines=[
        "15. 一辆汽车以 20 m/s 的速度匀速行驶，刹车后以 5 m/s² 的加速度做匀减速直线运动，",
        "求：（1）刹车后 6 s 内汽车通过的位移；（2）汽车停止前最后 1 s 内的位移。",
    ], answer="（1）40 m（2）2.5 m"),
    dict(id="wl-02", subject="物理", topic="牛顿第二定律", font="song", lines=[
        "16. 如图所示，质量 m = 2 kg 的物块静止在倾角 θ = 30° 的粗糙斜面上，物块与斜面间的",
        "动摩擦因数 μ = √3/3。现用沿斜面向上的恒力 F = 30 N 拉物块，g 取 10 m/s²。",
        "求物块的加速度大小。",
    ], answer="a = 5 m/s²，方向沿斜面向上", paper="grid", note="figure"),
    dict(id="wl-03", subject="物理", topic="电磁感应", font="hei", lines=[
        "17. 如图，足够长的金属导轨处于磁感应强度 B = 0.5 T 的匀强磁场中，导轨间距 L = 0.4 m，",
        "导体棒 MN 以 v = 10 m/s 的速度沿导轨向右匀速运动，电阻 R = 2 Ω，其余电阻不计。",
        "求：（1）感应电动势 E 的大小；（2）电阻 R 消耗的电功率 P。",
    ], answer="（1）E = 2 V（2）P = 2 W", note="figure"),
    dict(id="wl-04", subject="物理", topic="机械能守恒", font="song", lines=[
        "18. 一物体从离地面 h = 20 m 高处由静止自由下落，不计空气阻力，g 取 10 m/s²。",
        "求：（1）物体落地时的速度大小；（2）物体下落多长时间时，动能与重力势能相等。",
    ], answer="（1）20 m/s（2）t = √2 s"),

    # ---------------- 化学 ----------------
    dict(id="hx-01", subject="化学", topic="氧化还原反应", font="song", lines=[
        "19. 下列反应中，属于氧化还原反应的是（  ）",
        "A. CaCO₃ 高温分解生成 CaO 和 CO₂",
        "B. 盐酸与氢氧化钠溶液中和",
        "C. 铁与硫酸铜溶液反应生成硫酸亚铁和铜",
        "D. 二氧化碳溶于水生成碳酸",
    ], answer="C", note="hand"),
    dict(id="hx-02", subject="化学", topic="离子方程式", font="hei", lines=[
        "20. 下列离子方程式书写正确的是（  ）",
        "A. 铁与稀盐酸反应：2Fe + 6H⁺ = 2Fe³⁺ + 3H₂↑",
        "B. 碳酸钙与稀盐酸反应：CO₃²⁻ + 2H⁺ = CO₂↑ + H₂O",
        "C. 钠与水反应：2Na + 2H₂O = 2Na⁺ + 2OH⁻ + H₂↑",
        "D. 氢氧化钡溶液与稀硫酸反应：Ba²⁺ + SO₄²⁻ = BaSO₄↓",
    ], answer="C"),
    dict(id="hx-03", subject="化学", topic="化学计量", font="song", lines=[
        "21. 将 4 g NaOH 固体溶于水配成 500 mL 溶液，求该溶液的物质的量浓度。",
        "若从中取出 50 mL 溶液，其中 NaOH 的物质的量是多少？",
    ], answer="c = 0.2 mol/L；n = 0.01 mol"),
    dict(id="hx-04", subject="化学", topic="元素周期律", font="song", lines=[
        "22. 短周期元素 X、Y、Z 的原子序数依次增大，X 原子的最外层电子数为 2，",
        "Y 与 Z 同主族，Z 的单质是淡黄色固体（S）。回答下列问题：",
        "（1）写出 X 的元素符号；（2）比较 Y 与 Z 的非金属性强弱，并用原子结构解释原因。",
    ], answer="（1）X 为 Mg（或 Be）（2）非金属性 O > S，因为 O 原子电子层数少、原子半径小，得电子能力更强"),

    # ---------------- 生物 ----------------
    dict(id="sw-01", subject="生物", topic="细胞结构", font="song", lines=[
        "23. 下列关于细胞结构与功能的叙述，正确的是（  ）",
        "A. 所有细胞都含有核糖体和细胞膜",
        "B. 线粒体是所有生物进行有氧呼吸的主要场所",
        "C. 核糖体只能在电子显微镜下观察到，是合成脂质的场所",
        "D. 高尔基体与植物细胞壁的形成无关",
    ], answer="A"),
    dict(id="sw-02", subject="生物", topic="遗传规律", font="song", lines=[
        "24. 豌豆的高茎（D）对矮茎（d）为显性。将高茎豌豆与矮茎豌豆杂交，子一代全为高茎；",
        "让子一代自交，子二代中高茎与矮茎的数量比约为 3∶1。回答下列问题：",
        "（1）亲本的基因型是什么？（2）子二代高茎植株中，纯合子所占的比例是多少？",
    ], answer="（1）DD × dd（2）1/3"),
    dict(id="sw-03", subject="生物", topic="光合作用", font="hei", lines=[
        "25. 在光照充足、温度适宜的条件下，给某植物提供 H₂¹⁸O 进行光合作用。",
        "一段时间后，释放的氧气中是否含有 ¹⁸O？请说明理由。",
    ], answer="含有。光合作用释放的 O₂ 全部来自水的光解（2H₂O → 4H⁺ + O₂ + e⁻）", note="hand"),
    dict(id="sw-04", subject="生物", topic="生态系统", font="song", lines=[
        "26. 如图表示某生态系统的能量流动过程。输入第一营养级的能量为 464.6 J/(cm²·a)，",
        "第二营养级获得的能量为多少？能量在相邻两个营养级之间的传递效率一般是多少？",
    ], answer="传递效率约 10%～20%；第二营养级获得约 12.6%→ 图中数值", paper="ruled", note="figure"),

    # ---------------- 政治 ----------------
    dict(id="zz-01", subject="政治", topic="经济生活", font="song", lines=[
        "27. 近年来，我国新能源汽车产业快速发展，市场竞争日趋激烈，车型价格不断下降。",
        "这一现象说明（  ）",
        "①价值决定价格  ②供求关系影响价格  ③价格变动会影响需求  ④企业以营利为唯一目的",
        "A. ①②      B. ①③      C. ②④      D. ③④",
    ], answer="A"),
    dict(id="zz-02", subject="政治", topic="哲学", font="hei", lines=[
        "28. “守株待兔”的故事讽刺了那种把偶然当作必然、把局部经验当作普遍规律的人。",
        "从哲学角度看，这一故事的启示是（  ）",
        "A. 规律是客观的，必须按规律办事",
        "B. 矛盾双方在一定条件下可以相互转化",
        "C. 真理是具体的有条件的",
        "D. 整体统率部分，要树立全局观念",
    ], answer="A"),
    dict(id="zz-03", subject="政治", topic="政治生活", font="song", lines=[
        "29. 结合材料，说明我国政府为什么要坚持“以人民为中心”的发展思想。",
        "材料：某市政府将财政支出的 70% 以上用于教育、医疗、养老等民生领域。",
    ], answer="我国是人民民主专政的社会主义国家，政府是人民的政府，宗旨是为人民服务，坚持对人民负责的原则"),
    dict(id="zz-04", subject="政治", topic="文化生活", font="song", lines=[
        "30. 某地依托古镇资源打造“非遗+旅游”项目，既保护了传统文化，又带动了村民增收。",
        "运用“文化的传承与发展”的知识，分析该地做法的合理性。",
    ], answer="继承是发展的前提，发展是继承的必然要求；推动优秀传统文化创造性转化、创新性发展", paper="ruled"),

    # ---------------- 历史 ----------------
    dict(id="ls-01", subject="历史", topic="中国古代史", font="song", lines=[
        "31. 唐太宗说：“以铜为镜，可以正衣冠；以史为镜，可以知兴替；以人为镜，可以明得失。”",
        "这句话体现的治国理念是（  ）",
        "A. 严刑峻法  B. 虚心纳谏  C. 独尊儒术  D. 重农抑商",
    ], answer="B"),
    dict(id="ls-02", subject="历史", topic="中国近代史", font="hei", lines=[
        "32. 鸦片战争后，中国逐步沦为半殖民地半封建社会。下列事件中，",
        "标志着中国完全陷入半殖民地半封建社会深渊的是（  ）",
        "A. 《南京条约》签订  B. 《马关条约》签订  C. 《辛丑条约》签订  D. 《北京条约》签订",
    ], answer="C", note="hand"),
    dict(id="ls-03", subject="历史", topic="世界史", font="song", lines=[
        "33. 简述工业革命首先发生在英国的原因。",
    ], answer="君主立宪制确立提供政治前提；殖民贸易与圈地运动提供资本、市场与劳动力；工场手工业技术积累；自然资源丰富"),
    dict(id="ls-04", subject="历史", topic="史学方法", font="song", lines=[
        "34. 阅读材料，回答问题。",
        "    材料：1492 年，哥伦布率船队横渡大西洋，到达美洲。此后，欧洲与亚洲、非洲、美洲之间的",
        "联系日益紧密，世界市场的雏形开始出现。",
        "    问题：根据材料并结合所学知识，指出新航路开辟的主要影响。",
    ], answer="世界由分散走向整体；欧洲商贸中心转移；引发商业革命与价格革命；殖民扩张给亚非拉带来灾难", paper="ruled"),

    # ---------------- 地理 ----------------
    dict(id="dl-01", subject="地理", topic="自然地理", font="song", lines=[
        "35. 读“某地气温曲线和降水量柱状图”，回答问题：",
        "（1）该地的气候类型是什么？（2）该气候条件下发育的典型植被是什么？",
        "（图示特征：最冷月均温 3℃，最热月均温 26℃，年降水量约 700 mm，夏季多雨）",
    ], answer="温带季风气候；温带落叶阔叶林", note="figure"),
    dict(id="dl-02", subject="地理", topic="人文地理", font="hei", lines=[
        "36. 近年来，我国东部沿海地区部分劳动密集型产业向中西部转移。简述产业转移",
        "对承接地区（中西部）的有利影响。",
    ], answer="增加就业机会；促进工业化和城市化；带动相关产业发展；加快经济发展；可能带来环境污染等不利影响"),
    dict(id="dl-03", subject="地理", topic="区域地理", font="song", lines=[
        "37. 新疆是我国重要的棉花产区。分析新疆种植棉花的区位优势条件。",
    ], answer="光照充足，昼夜温差大；有冰雪融水作为灌溉水源；沙质土壤；地广人稀，机械化程度高；国家政策支持", paper="ruled"),
    dict(id="dl-04", subject="地理", topic="地球运动", font="song", lines=[
        "38. 当北京时间（东八区）为 6 月 22 日 12:00 时，",
        "（1）伦敦（中时区）的区时是多少？（2）此时太阳直射点的位置在哪里？",
    ], answer="（1）6 月 22 日 4:00（2）北回归线（23°26′N）"),
]


HAND_ANSWERS = {'yw-01': ['（1）黄鹤之飞尚不得过，猿猱欲度愁攀援', '（2）沙鸥翔集，锦鳞游泳'], 'yw-02': ['译：燕雀怎么知道鸿鹄的志向呢！', '“安”译为“怎么”，“之”为结构助词“的”'], 'yw-03': ['选A  叹为观止：赞美所见事物好到极点'], 'yw-04': ['拟人、排比。写出园子充满生机，', '表达了作者对自由童年生活的怀念。'], 'sx-01': ['（1）设f(x)=a(x+1)(x−3)，代入C(0,−3)', '  得 a=1，∴ f(x)=x²−2x−3', '（2）x<1时y随x增大而减小，最小值−4'], 'sx-02': ['（1）c²=a²+b²−2abcosC=4+9−6=7', '  ∴ c=√7', '（2）sinA/a=sinC/c，sinA=3×(√3/2)/√7=√21/7'], 'sx-03': ['（1）a₃=a₁+2d=7，S₄=4a₁+6d=24', '  解得 a₁=3，d=2，∴ aₙ=2n+1', '（2）bₙ=1/[(2n+1)(2n+3)]=½[1/(2n+1)−1/(2n+3)]', '  ∴ Tₙ=n/(3(2n+3))'], 'wl-01': ['（1）t停=20/5=4s<6s，x=20×4−½×5×16=40m', '（2）最后1s内位移=½×5×1²=2.5m'], 'wl-02': ['F−mgsinθ−μmgcosθ=ma', '30−10−10×(√3/3)×(√3/2)=2a', '30−10−5=2a，a=7.5m/s²'], 'wl-04': ['（1）v=√(2gh)=√400=20m/s', '（2）mgh/2=½mv²，v=10m/s，t=v/g=1s'], 'hx-01': ['选C  Fe→Fe²⁺失电子被氧化，Cu²⁺→Cu'], 'hx-02': ['选C  A应为Fe²⁺，B中CaCO₃不拆，D漏写H⁺+OH⁻'], 'hx-03': ['n(NaOH)=4/40=0.1mol', 'c=0.1/0.5=0.2mol/L', 'n=0.2×0.05=0.01mol'], 'sw-02': ['（1）亲本 DD × dd', '（2）子二代高茎 DD:Dd=1:2，纯合子占1/3'], 'sw-03': ['含有。光合作用释放的O₂全部来自水的光解', 'H₂¹⁸O光解产生¹⁸O₂'], 'ls-02': ['选C  《辛丑条约》签订标志完全沦为半殖民地半封建社会'], 'ls-03': ['①政治：君主立宪制确立 ②资本：殖民贸易、圈地运动', '③市场：殖民地广阔 ④技术：工场手工业积累'], 'dl-02': ['有利：增加就业，促进工业化和城市化，', '带动相关产业，促进经济发展', '不利：可能带来环境污染'], 'dl-04': ['（1）伦敦比北京晚8小时，为6月22日4:00', '（2）太阳直射北回归线（23°26′N）'], 'yy-02': ['11. B  12. A'], 'yy-04': ['Dear Peter,', "  I'm glad to tell you about the Spring Festival.", '  It falls on the first day of the Chinese lunar year...', '  Yours, Li Hua']}


def make_paper(rng: random.Random, kind: str | None, dim: bool, tint) -> Image.Image:
    """生成带纹理的纸张底图。"""
    base = np.full((H, W, 3), 245, dtype=np.float32)
    # 轻微明暗渐变 + 颗粒噪声
    grad = np.linspace(1.0, 0.93, H, dtype=np.float32)[:, None, None]
    noise = np.random.default_rng(rng.randrange(1 << 30)).normal(0, 3.2, (H, W, 1)).astype(np.float32)
    arr = base * grad + noise
    arr[..., 0] += tint[0]
    arr[..., 1] += tint[1]
    arr[..., 2] += tint[2]
    if dim:
        arr *= 0.72
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
    draw = ImageDraw.Draw(img)
    if kind == "ruled":
        for y in range(260, H - 120, 52):
            draw.line([(90, y), (W - 90, y)], fill=(150, 180, 220), width=2)
    elif kind == "grid":
        for x in range(100, W - 60, 40):
            draw.line([(x, 200), (x, H - 100)], fill=(205, 215, 205), width=1)
        for y in range(200, H - 100, 40):
            draw.line([(100, y), (W - 60, y)], fill=(205, 215, 205), width=1)
    return img


def wrap(line: str, fnt, max_width: int) -> list[str]:
    out, cur = [], ""
    for ch in line:
        if draw_width(cur + ch, fnt) > max_width and cur:
            out.append(cur)
            cur = ch
        else:
            cur += ch
    if cur:
        out.append(cur)
    return out


def draw_width(text: str, fnt) -> float:
    return fnt.getlength(text)


INK_FONT = FONT_DIR / "STXINGKA.TTF"


def draw_handwriting(draw: ImageDraw.ImageDraw, xy, text: str, size: int, ink, rng) -> int:
    """逐字模拟手写：随机基线抖动、字距略变、整行微倾斜。返回行高。"""
    fnt = ImageFont.truetype(str(INK_FONT), size)
    x, y = xy
    tilt = rng.uniform(-0.6, 1.0)  # 整行逐字下沉/上升
    fb = ImageFont.truetype(str(FALLBACK_FONT), size)
    for ch in text:
        f = fb if _is_notdef(fnt, ch) else fnt
        dy = tilt * (x - xy[0]) / 60 + rng.uniform(-2.5, 2.5)
        draw.text((x, y + dy), ch, font=f, fill=ink)
        x += f.getlength(ch) + rng.uniform(0.5, 3.0)
    return size + 14


def render_handwritten(case: dict, rng: random.Random) -> Image.Image:
    """打印题目 + 学生手写作答 + 教师红笔批改。"""
    img = make_paper(rng, case.get("paper"), dim=(rng.random() < 0.15),
                     tint=rng.choice([(0, 0, 0), (4, 2, -6), (-2, 2, 4)]))
    draw = ImageDraw.Draw(img)
    f_body = font("song", 36)
    x = rng.randint(110, 150)
    y = rng.randint(120, 200)
    for line in case["lines"]:
        for seg in wrap(line, f_body, W - x - 120):
            draw_text(draw, (x, y), seg, f_body, (30, 30, 34))
            y += 50
        y += 4
    y += 26
    # 分隔线：题目与手写作答之间
    draw.line([(x, y), (W - x - 40, y)], fill=(120, 120, 120), width=2)
    y += 30

    ink = rng.choice([(18, 38, 120), (18, 38, 120), (25, 25, 30)])
    size = rng.randint(40, 48)
    for line in HAND_ANSWERS[case["id"]]:
        y += draw_handwriting(draw, (x + rng.randint(10, 60), y), line, size, ink, rng) + 8

    # 教师红笔批改
    red = (205, 30, 30)
    if rng.random() < 0.75:
        hx, hy = W - rng.randint(260, 380), rng.randint(110, 170)
        draw_handwriting(draw, (hx, hy), f"{rng.randint(78, 98)}分", 60, red, rng)
    for _ in range(rng.randint(1, 3)):
        mx, my = rng.randint(x + 40, W - 300), rng.randint(260, max(300, y - 40))
        draw_handwriting(draw, (mx, my), rng.choice(["✓", "✗", "?"]), 46, red, rng)

    img = img.rotate(rng.uniform(-1.8, 1.8), resample=Image.BICUBIC,
                     fillcolor=rng.choice([(70, 68, 64), (40, 40, 40)]), expand=False)
    img = perspective(img, rng)
    img = img.filter(ImageFilter.GaussianBlur(rng.uniform(0.3, 1.0)))
    return img


def render_question(case: dict, rng: random.Random) -> Image.Image:
    img = make_paper(rng, case.get("paper"), dim=(rng.random() < 0.18),
                     tint=rng.choice([(0, 0, 0), (4, 2, -6), (-2, 2, 4)]))
    draw = ImageDraw.Draw(img)
    f_body = font(case["font"], 40)
    f_head = font("hei", 40)

    y = rng.randint(150, 260)
    x = rng.randint(100, 150)
    for i, line in enumerate(case["lines"]):
        f = f_head if i == 0 else f_body
        for seg in wrap(line, f, W - x - 110):
            draw_text(draw, (x, y), seg, f, (28, 28, 32))
            y += 58
        y += 6
    bottom = y

    # 页脚页码（真实试卷常见噪声）
    draw.text((W // 2 - 60, H - 90), f"— {rng.randint(1, 6)} —", font=font("song", 30), fill=(90, 90, 90))

    # 手写批注（红笔）
    if case.get("note") == "hand":
        hand = font("hand", rng.randint(44, 54))
        draw.text((x + 40, bottom + 40), rng.choice(["错因：概念不清", "注意公式！ ", "再看一遍", "易错！"]),
                  font=hand, fill=(200, 30, 30))
        # 红色波浪线
        wy = bottom + 12
        pts = []
        for px in range(x, min(x + rng.randint(300, 700), W - 120), 6):
            pts.append((px, wy + 6 * math.sin(px / 9)))
        draw.line(pts, fill=(200, 30, 30), width=3)

    # 简易示意图
    if case.get("note") == "figure":
        fx, fy = W // 2 - 150, bottom + 60
        draw.rectangle([fx, fy, fx + 300, fy + 180], outline=(30, 30, 30), width=3)
        draw.line([(fx, fy + 180), (fx + 150, fy), (fx + 300, fy + 180)], fill=(30, 30, 30), width=3)
        draw.text((fx + 110, fy + 190), "图 1", font=font("song", 28), fill=(60, 60, 60))

    # 轻微倾斜 + 透视 + 阴影，模拟手机拍摄
    img = img.rotate(rng.uniform(-1.8, 1.8), resample=Image.BICUBIC,
                     fillcolor=rng.choice([(70, 68, 64), (40, 40, 40)]), expand=False)
    img = perspective(img, rng)
    img = img.filter(ImageFilter.GaussianBlur(rng.uniform(0.3, 1.1)))
    return img


def perspective(img: Image.Image, rng: random.Random) -> Image.Image:
    """把源图四角略作内缩/抖动的四边形映射到整幅输出，得到轻微透视。PIL QUAD 顺序：左上、左下、右下、右上。"""
    w, h = img.size
    d = rng.randint(6, 22)
    m = 40  # 先留边，避免抖动越界
    quad = [(m + rng.randint(0, d), m + rng.randint(0, d)),
            (m + rng.randint(0, d), h - m - rng.randint(0, d)),
            (w - m - rng.randint(0, d), h - m - rng.randint(0, d)),
            (w - m - rng.randint(0, d), m + rng.randint(0, d))]
    return img.transform((w - 2 * m, h - 2 * m), Image.QUAD, sum([list(p) for p in quad], []), Image.BICUBIC)


def main() -> None:
    rng = random.Random(20261216)
    OUT.mkdir(parents=True, exist_ok=True)
    index = []
    for case in CASES:
        img = render_question(case, rng)
        name = f"{case['id']}.jpg"
        img.save(OUT / name, quality=88, optimize=True)
        index.append({
            "id": case["id"], "file": name, "subject": case["subject"], "topic": case["topic"],
            "answer": case["answer"], "expected_text": "\n".join(case["lines"]),
        })
    (OUT / "cases.json").write_text(json.dumps(index, ensure_ascii=False, indent=2), encoding="utf-8")

    hw_dir = OUT / "handwritten"
    hw_dir.mkdir(exist_ok=True)
    hw_index = []
    for case in CASES:
        if case["id"] not in HAND_ANSWERS:
            continue
        img = render_handwritten(case, rng)
        name = f"{case['id']}-hand.jpg"
        img.save(hw_dir / name, quality=88, optimize=True)
        hw_index.append({"id": case["id"] + "-hand", "file": "handwritten/" + name,
                         "subject": case["subject"], "topic": case["topic"],
                         "answer": chr(10).join(HAND_ANSWERS[case["id"]]),
                         "expected_text": chr(10).join(case["lines"])})
    (hw_dir / "cases.json").write_text(json.dumps(hw_index, ensure_ascii=False, indent=2), encoding="utf-8")
    hw_rows = chr(10).join(
        f"| {c['id']} | {c['subject']} | {c['topic']} | {c['file'].split('/')[-1]} |" for c in hw_index
    )
    # README
    rows = "\n".join(
        f"| {c['id']} | {c['subject']} | {c['topic']} | {c['file']} | {c['answer']} |" for c in index
    )
    readme = f"""# 各学科单题样图（合成）

共 {len(index)} 张，一张图一道题，覆盖语文 / 数学 / 英语 / 物理 / 化学 / 生物 / 政治 / 历史 / 地理。
由 `scripts/gen_cases.py` 生成（合成纸张 + 随机倾斜/透视/噪点/手写批注），不含任何真实试卷，可随意提交与分发。

## 用途
- 拍照 → 调整边框 → 切题：把图片导入手机相册，用 App 的「相册导入」逐张测试。
- OCR / 切题回归：`cases.json` 里每张图的 `expected_text` 是渲染用的题干，可作识别准确率对照。
- 打印后拍摄：直接打印任意一张图片即为一张 A4 单题试卷。

## 清单（纯打印题）

| ID | 学科 | 知识点 | 文件 | 答案 |
|---|---|---|---|---|
{rows}

## 打印题 + 手写作答（`handwritten/`，{len(hw_index)} 张）

上半部分为打印题目，分隔线以下是模拟学生用蓝/黑笔手写的作答，右上角有红笔得分，正文有 ✓/✗ 批改痕迹。
用于测试「手写作答混在题目里」时切题边界是否正确。

| ID | 学科 | 知识点 | 文件 |
|---|---|---|---|
{hw_rows}
"""
    (OUT / "README.md").write_text(readme, encoding="utf-8")
    print(f"generated {len(index)} images -> {OUT}")


if __name__ == "__main__":
    main()
