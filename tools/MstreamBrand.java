import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Generates a consistent, original Mstream mark for the Windows launcher and UI. */
public class MstreamBrand {
    static final Color GOLD = new Color(0xD4AF37);
    static final Color PALE = new Color(0xF4D878);
    static final Color BLACK = new Color(0x080808);
    static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
    static void mark(Graphics2D parent, double x, double y, double size) {
        Graphics2D g = (Graphics2D) parent.create();
        quality(g); g.translate(x,y); g.scale(size/256,size/256);
        g.setColor(BLACK); g.fill(new RoundRectangle2D.Double(4,4,248,248,57,57));
        g.setPaint(new GradientPaint(42,40,PALE,205,218,GOLD));
        // Bold geometric M, with a central arrow-shaped negative space.
        Path2D p = new Path2D.Double();
        p.moveTo(46,191); p.lineTo(46,65); p.lineTo(78,65);
        p.lineTo(128,125); p.lineTo(178,65); p.lineTo(210,65);
        p.lineTo(210,191); p.lineTo(180,191); p.lineTo(180,112);
        p.lineTo(128,171); p.lineTo(76,112); p.lineTo(76,191); p.closePath();
        g.fill(p); g.dispose();
    }
    static BufferedImage icon(int n) {
        BufferedImage im = new BufferedImage(n,n,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics(); mark(g,0,0,n); g.dispose(); return im;
    }
    static byte[] png(BufferedImage im) throws IOException {
        ByteArrayOutputStream b=new ByteArrayOutputStream(); ImageIO.write(im,"png",b); return b.toByteArray();
    }
    static void ico(Path path) throws IOException {
        int[] sizes={16,24,32,48,64,128,256};
        byte[][] images=new byte[sizes.length][];
        int total=6+16*sizes.length;
        for(int i=0;i<sizes.length;i++){images[i]=png(icon(sizes[i]));total+=images[i].length;}
        ByteBuffer b=ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        b.putShort((short)0).putShort((short)1).putShort((short)sizes.length);
        int offset=6+16*sizes.length;
        for(int i=0;i<sizes.length;i++){
            b.put((byte)sizes[i]).put((byte)sizes[i]).put((byte)0).put((byte)0);
            b.putShort((short)1).putShort((short)32).putInt(images[i].length).putInt(offset);
            offset+=images[i].length;
        }
        for(byte[] image:images)b.put(image);
        Files.write(path,b.array());
    }
    static void splash(Path path) throws IOException {
        BufferedImage old=ImageIO.read(path.toFile());
        if(old==null)throw new IOException("Cannot read splash dimensions: "+path);
        int w=old.getWidth(),h=old.getHeight();
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=im.createGraphics(); quality(g);g.setColor(BLACK);g.fillRect(0,0,w,h);
        double s=Math.min(w*0.23,h*0.42);
        mark(g,(w-s)/2,(h-s)/2-h*0.09,s);
        g.setFont(new Font("SansSerif",Font.BOLD,Math.max(12,(int)(h*0.13))));
        g.setColor(GOLD);String name="Mstream";FontMetrics fm=g.getFontMetrics();
        g.drawString(name,(w-fm.stringWidth(name))/2,(int)(h*0.79));g.dispose();
        ImageIO.write(im,"png",path.toFile());
    }
    public static void main(String[] args) throws IOException {
        Path root=Path.of("app","src","main");
        Files.write(root.resolve("icons/icon.png"),png(icon(256)));
        Files.write(root.resolve("resources/app-icon.png"),png(icon(256)));
        ico(root.resolve("icons/icon.ico"));
        for(String file:new String[]{"splash.png","splash@150pct.png","splash@200pct.png"})splash(root.resolve("splash").resolve(file));
        System.out.println("Generated Mstream PNG, multi-resolution ICO, and splash assets.");
    }
}
