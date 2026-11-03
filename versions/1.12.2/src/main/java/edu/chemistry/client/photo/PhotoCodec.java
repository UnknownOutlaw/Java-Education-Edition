package edu.chemistry.client.photo;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/**
 * Reading and writing pictures. Portfolio pictures are PNG files. Photo items carry a JPEG copy instead: an item can
 * only carry {@link edu.chemistry.photo.Photos#MAX_BYTES}, and as a JPEG the picture keeps its full detail in that space.
 */
public final class PhotoCodec {
    private PhotoCodec() {
    }

    /** a picture from PNG or JPEG bytes, as opaque RGB */
    public static BufferedImage decode(byte[] bytes) throws IOException {
        BufferedImage picture = ImageIO.read(new ByteArrayInputStream(bytes));
        if (picture == null) throw new IOException("Not a picture");
        return rgb(picture);
    }

    static BufferedImage rgb(BufferedImage image) {
        if (image.getType() == BufferedImage.TYPE_INT_RGB) return image;
        BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        out.getGraphics().drawImage(image, 0, 0, null);
        return out;
    }

    /** a copy whose longer side is at most {@code maxSide} (the same picture if it's already no bigger; never enlarged) */
    public static BufferedImage scaled(BufferedImage image, int maxSide) {
        int longest = Math.max(image.getWidth(), image.getHeight());
        if (longest <= maxSide) return image;
        float scale = maxSide / (float) longest;
        return resize(image, 0, 0, image.getWidth(), image.getHeight(), Math.max(1, Math.round(image.getWidth() * scale)),
            Math.max(1, Math.round(image.getHeight() * scale)));
    }

    /** part of a picture, resized smoothly */
    public static BufferedImage resize(BufferedImage image, int x, int y, int w, int h, int toW, int toH) {
        BufferedImage out = new BufferedImage(toW, toH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(image, 0, 0, toW, toH, x, y, x + w, y + h, null);
        g.dispose();
        return out;
    }

    /** the picture as a JPEG of the given quality (0 to 1), shrunk so its longer side is at most {@code maxSide} */
    public static byte[] jpeg(BufferedImage image, int maxSide, float quality) throws IOException {
        BufferedImage picture = rgb(scaled(image, maxSide));
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) throw new IOException("This Java can't write JPEG pictures");
        ImageWriter writer = writers.next();
        ImageWriteParam settings = writer.getDefaultWriteParam();
        settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        settings.setCompressionQuality(quality);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(out);
            writer.write(null, new IIOImage(picture, null, null), settings);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    /** the picture as a PNG, shrunk so its longer side is at most {@code maxSide} */
    public static byte[] png(BufferedImage image, int maxSide) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(scaled(image, maxSide), "png", bytes);
        return bytes.toByteArray();
    }

    /** PNG bytes for a picture given as PNG or JPEG (the portfolio keeps PNG files) */
    public static byte[] toPng(byte[] bytes) throws IOException {
        if (!edu.chemistry.photo.Photos.isJpeg(bytes)) return bytes;
        return png(decode(bytes), Integer.MAX_VALUE);
    }
}
