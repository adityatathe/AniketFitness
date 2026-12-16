package com.aniket.aniketfitness.Service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdfwriter.compress.CompressParameters;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Service;

/** Compresses client-uploaded images and PDFs to small KB sizes while preserving visual quality. */
@Service
public class FileCompressionService {

    private static final int MAX_IMAGE_DIM = 1600;
    private static final int TARGET_IMAGE_BYTES = 180 * 1024;
    private static final int MAX_PDF_IMAGE_DIM = 1400;

    public record CompressedFile(byte[] bytes, String fileName, String mimeType) {}

    public CompressedFile compress(byte[] originalBytes, String fileName, String mimeType) {
        if (originalBytes == null || originalBytes.length == 0) {
            return new CompressedFile(originalBytes, fileName, mimeType);
        }
        String lowerName = fileName != null ? fileName.toLowerCase(Locale.ROOT) : "";
        String lowerMime = mimeType != null ? mimeType.toLowerCase(Locale.ROOT) : "";

        if (lowerMime.startsWith("image/") || lowerName.matches(".*\\.(jpg|jpeg|png|webp|bmp)$")) {
            return compressImage(originalBytes, fileName, mimeType);
        }
        if ("application/pdf".equals(lowerMime) || lowerName.endsWith(".pdf")) {
            return compressPdf(originalBytes, fileName, mimeType);
        }
        return new CompressedFile(originalBytes, fileName, mimeType);
    }

    private CompressedFile compressImage(byte[] originalBytes, String fileName, String mimeType) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(originalBytes));
            if (source == null) {
                return new CompressedFile(originalBytes, fileName, mimeType);
            }
            BufferedImage scaled = scaleAndFlattenRgb(source, MAX_IMAGE_DIM);
            byte[] best = encodeJpeg(scaled, 0.80f);
            for (float q = 0.72f; q >= 0.54f && best.length > TARGET_IMAGE_BYTES; q -= 0.08f) {
                byte[] candidate = encodeJpeg(scaled, q);
                if (candidate.length < best.length) {
                    best = candidate;
                }
            }
            if (best.length > 0 && best.length < originalBytes.length) {
                String outName = replaceExtension(fileName, "jpg");
                return new CompressedFile(best, outName, "image/jpeg");
            }
        } catch (Exception ignored) {
            // Fall back to original bytes if ImageIO cannot decode the format
        }
        return new CompressedFile(originalBytes, fileName, mimeType);
    }

    private CompressedFile compressPdf(byte[] originalBytes, String fileName, String mimeType) {
        try (PDDocument doc = Loader.loadPDF(originalBytes)) {
            if (doc.isEncrypted()) {
                return new CompressedFile(originalBytes, fileName, mimeType);
            }
            for (PDPage page : doc.getPages()) {
                PDResources resources = page.getResources();
                if (resources == null) continue;
                for (COSName name : resources.getXObjectNames()) {
                    if (!resources.isImageXObject(name)) continue;
                    PDXObject xObj = resources.getXObject(name);
                    if (!(xObj instanceof PDImageXObject imgObj)) continue;
                    BufferedImage raw = imgObj.getImage();
                    if (raw == null) continue;
                    BufferedImage scaled = scaleAndFlattenRgb(raw, MAX_PDF_IMAGE_DIM);
                    PDImageXObject compressedImg = JPEGFactory.createFromImage(doc, scaled, 0.72f);
                    resources.put(name, compressedImg);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out, CompressParameters.DEFAULT_COMPRESSION);
            byte[] compressedBytes = out.toByteArray();
            if (compressedBytes.length > 0 && compressedBytes.length < originalBytes.length) {
                return new CompressedFile(compressedBytes, fileName, "application/pdf");
            }
        } catch (Exception ignored) {
            // Fall back to original PDF if encrypted or unsupported structure
        }
        return new CompressedFile(originalBytes, fileName, mimeType);
    }

    private static BufferedImage scaleAndFlattenRgb(BufferedImage src, int maxDim) {
        int w = src.getWidth();
        int h = src.getHeight();
        double scale = 1.0;
        if (w > maxDim || h > maxDim) {
            scale = Math.min((double) maxDim / w, (double) maxDim / h);
        }
        int targetW = Math.max(1, (int) Math.round(w * scale));
        int targetH = Math.max(1, (int) Math.round(h * scale));

        BufferedImage rgb = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, targetW, targetH);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, targetW, targetH, null);
        g.dispose();
        return rgb;
    }

    private static byte[] encodeJpeg(BufferedImage img, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            throw new IOException("No JPEG writer available");
        }
        ImageWriter writer = writers.next();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(img, null, null), param);
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }

    private static String replaceExtension(String fileName, String ext) {
        if (fileName == null || fileName.isBlank()) {
            return "upload." + ext;
        }
        int dot = fileName.lastIndexOf('.');
        return (dot > 0 ? fileName.substring(0, dot) : fileName) + "." + ext;
    }
}
