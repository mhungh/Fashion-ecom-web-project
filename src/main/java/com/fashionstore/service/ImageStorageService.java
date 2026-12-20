package com.fashionstore.service;

import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import java.io.*;
import java.nio.file.*;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

public class ImageStorageService {
    public static final int MAX_BYTES = 5 * 1024 * 1024;
    private final Path root;

    public ImageStorageService(String deployedRoot) throws IOException {
        String configured = System.getenv("UPLOAD_DIR");
        if (configured == null || !Path.of(configured).isAbsolute())
            throw new IOException("UPLOAD_DIR must be an absolute directory");
        Path dir = Path.of(configured);
        Files.createDirectories(dir);
        root = dir.toRealPath();
        if (deployedRoot != null && root.startsWith(Path.of(deployedRoot).toRealPath()))
            throw new IOException("UPLOAD_DIR must be outside the deployed application");
    }

    public String save(InputStream input) throws IOException {
        byte[] bytes = input.readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) throw new IllegalArgumentException("Image exceeds 5 MiB");
        String extension = format(bytes);
        String filename = UUID.randomUUID() + "." + extension;
        Path destination = path(filename);
        try (OutputStream out = Files.newOutputStream(destination, StandardOpenOption.CREATE_NEW)) {
            try {
                out.write(bytes);
            } catch (IOException ex) {
                Files.deleteIfExists(destination);
                throw ex;
            }
        }
        return filename;
    }

    private String format(byte[] bytes) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IllegalArgumentException("Unknown image format");
            ImageReader reader = readers.next();
            try {
                String name = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (name.equals("jpeg")) name = "jpg";
                if (!name.equals("jpg") && !name.equals("png") && !name.equals("webp"))
                    throw new IllegalArgumentException("Expected JPG, PNG or WEBP");
                reader.setInput(in);
                // Bound decoded memory before loading compressed pixels.
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 24000000L)
                    throw new IllegalArgumentException("Image exceeds 24 megapixels");
                reader.read(0);
                return name;
            } catch (IOException ex) {
                throw new IllegalArgumentException("Damaged image", ex);
            } finally {
                reader.dispose();
            }
        }
    }

    public Path path(String filename) {
        if (!filename.matches("[a-f0-9-]{36}[.](jpg|png|webp)"))
            throw new IllegalArgumentException("Invalid stored filename");
        return root.resolve(filename);
    }

    public void remove(String filename) throws IOException {
        Files.deleteIfExists(path(filename));
    }
}
