package com.egrisar.recettes.media.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

import com.egrisar.recettes.common.error.ApiException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Valide une image téléversée (type réel, taille, dimensions) puis produit une version
 * pleine taille (1600 px maximum) et une vignette carrée (400 px, recadrée au centre).
 * Formats acceptés : JPEG et PNG. Tout est réencodé en JPEG : les métadonnées sont supprimées.
 */
@Component
public class ImageProcessor {

    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int MAX_SOURCE_SIDE = 6000;
    private static final int FULL_MAX_SIDE = 1600;
    private static final int THUMB_SIDE = 400;

    public record Processed(byte[] full, byte[] thumb) {
    }

    public Processed process(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Aucune image reçue.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "IMAGE_TOO_LARGE",
                    "L'image dépasse 5 Mo.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Image illisible.");
        }
        if (!isJpegOrPng(bytes)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE",
                    "Format non accepté : JPEG ou PNG uniquement.");
        }
        BufferedImage source = decode(bytes);
        if (source.getWidth() > MAX_SOURCE_SIDE || source.getHeight() > MAX_SOURCE_SIDE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Dimensions de l'image trop grandes.");
        }
        BufferedImage rgb = toRgb(source);
        BufferedImage full = scaleToFit(rgb, FULL_MAX_SIDE);
        BufferedImage thumb = centerSquare(rgb, THUMB_SIDE);
        return new Processed(encodeJpeg(full), encodeJpeg(thumb));
    }

    /** Vérifie les octets réels du fichier, sans se fier au type déclaré par le client. */
    static boolean isJpegOrPng(byte[] b) {
        boolean jpeg = b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
        boolean png = b.length > 8 && Arrays.equals(Arrays.copyOfRange(b, 0, 8),
                new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
        return jpeg || png;
    }

    private static BufferedImage decode(byte[] bytes) {
        try {
            BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
            if (image == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Image illisible.");
            }
            return image;
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Image illisible.");
        }
    }

    private static BufferedImage toRgb(BufferedImage source) {
        BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return rgb;
    }

    private static BufferedImage scaleToFit(BufferedImage image, int maxSide) {
        double ratio = Math.min(1.0, (double) maxSide / Math.max(image.getWidth(), image.getHeight()));
        int w = Math.max(1, (int) Math.round(image.getWidth() * ratio));
        int h = Math.max(1, (int) Math.round(image.getHeight() * ratio));
        return draw(image, w, h, 0, 0, image.getWidth(), image.getHeight());
    }

    private static BufferedImage centerSquare(BufferedImage image, int side) {
        int crop = Math.min(image.getWidth(), image.getHeight());
        int x = (image.getWidth() - crop) / 2;
        int y = (image.getHeight() - crop) / 2;
        return draw(image, side, side, x, y, crop, crop);
    }

    private static BufferedImage draw(BufferedImage src, int w, int h, int sx, int sy, int sw, int sh) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, sx, sy, sx + sw, sy + sh, null);
        g.dispose();
        return out;
    }

    private static byte[] encodeJpeg(BufferedImage image) {
        try {
            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.85f);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (ImageOutputStream stream = ImageIO.createImageOutputStream(out)) {
                writer.setOutput(stream);
                writer.write(null, new IIOImage(image, null, null), param);
            } finally {
                writer.dispose();
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Image non encodable.");
        }
    }
}
