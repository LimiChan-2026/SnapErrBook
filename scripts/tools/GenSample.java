import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * 生成内置样题图片（T-23 垂直切片用）。用法：
 *   javac -d /tmp/gen scripts/tools/GenSample.java
 *   java -cp /tmp/gen GenSample app/src/main/assets/sample_exam.png
 */
public final class GenSample {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("usage: GenSample <output.png>");
            System.exit(2);
        }
        int w = 1240;
        int h = 1754;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 44));

        String[] title = {"期末数学练习（样题）"};
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, 48));
        g.drawString(title[0], 100, 120);

        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, 44));
        String[] lines = {
            "1. 计算 2+3 的值",
            "答：5",
            "2. 计算 7×8 的值",
            "答：56",
            "3. 求 12÷4 的值",
            "答：3",
        };
        int y = 240;
        for (String line : lines) {
            g.drawString(line, 100, y);
            y += 110;
        }

        g.dispose();
        File out = new File(args[0]);
        File parent = out.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        ImageIO.write(img, "png", out);
        System.out.println("written " + out.getAbsolutePath() + " (" + out.length() + " bytes)");
    }
}
