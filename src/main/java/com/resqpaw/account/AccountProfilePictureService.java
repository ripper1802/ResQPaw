package com.resqpaw.account;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Optional;

@Service
public class AccountProfilePictureService {

    private static final long MAX_UPLOAD_BYTES = 2L * 1024 * 1024;
    private static final int MAX_IMAGE_DIMENSION = 4096;
    private static final long MAX_IMAGE_PIXELS = 16_000_000L;
    private static final int AVATAR_SIZE = 256;

    private final AccountService accountService;
    private final AccountProfilePictureRepository profilePictureRepository;

    public AccountProfilePictureService(
            AccountService accountService,
            AccountProfilePictureRepository profilePictureRepository) {
        this.accountService = accountService;
        this.profilePictureRepository = profilePictureRepository;
    }

    @Transactional
    public void updateProfilePicture(String email, MultipartFile picture) throws IOException {
        if (picture == null || picture.isEmpty()) {
            throw new IllegalArgumentException("Choose a PNG or JPEG profile picture.");
        }
        if (picture.getSize() > MAX_UPLOAD_BYTES) {
            throw new IllegalArgumentException("Profile pictures must be 2 MB or smaller.");
        }

        byte[] sourceData = picture.getBytes();
        if (sourceData.length > MAX_UPLOAD_BYTES) {
            throw new IllegalArgumentException("Profile pictures must be 2 MB or smaller.");
        }
        byte[] imageData = normalizeImage(sourceData);
        Account account = accountService.findByEmail(email);
        profilePictureRepository.saveAndFlush(
                new AccountProfilePicture(account.getId(), imageData, "image/png"));
    }

    @Transactional(readOnly = true)
    public Optional<AccountProfilePicture> findProfilePicture(Long accountId, String viewerEmail) {
        Account viewer = accountService.findByEmail(viewerEmail);
        if (!viewer.getId().equals(accountId) && viewer.getRole() != AccountRole.SUPERADMIN) {
            throw new AccessDeniedException("You may only view your own profile picture.");
        }
        return profilePictureRepository.findById(accountId);
    }

    private byte[] normalizeImage(byte[] sourceData) throws IOException {
        return createAvatar(readImage(sourceData));
    }

    private BufferedImage readImage(byte[] sourceData) {
        try (ImageInputStream imageInput = ImageIO.createImageInputStream(new ByteArrayInputStream(sourceData))) {
            if (imageInput == null) {
                throw invalidImage();
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                throw invalidImage();
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInput, true, true);
                String format = reader.getFormatName();
                if (!format.equalsIgnoreCase("png") && !format.equalsIgnoreCase("jpeg")) {
                    throw invalidImage();
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0
                        || width > MAX_IMAGE_DIMENSION
                        || height > MAX_IMAGE_DIMENSION
                        || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new IllegalArgumentException(
                            "Profile pictures must be 4096 pixels or smaller in each dimension.");
                }

                BufferedImage decoded = reader.read(0);
                if (decoded == null) {
                    throw invalidImage();
                }
                return decoded;
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("The selected file is not a valid PNG or JPEG image.", exception);
        }
    }

    private byte[] createAvatar(BufferedImage source) throws IOException {
        int side = Math.min(source.getWidth(), source.getHeight());
        int sourceX = (source.getWidth() - side) / 2;
        int sourceY = (source.getHeight() - side) / 2;
        BufferedImage avatar = new BufferedImage(AVATAR_SIZE, AVATAR_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = avatar.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.drawImage(
                    source,
                    0, 0, AVATAR_SIZE, AVATAR_SIZE,
                    sourceX, sourceY, sourceX + side, sourceY + side,
                    null);
        } finally {
            graphics.dispose();
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        if (!ImageIO.write(avatar, "png", output)) {
            throw new IOException("No PNG encoder is available.");
        }
        return output.toByteArray();
    }

    private IllegalArgumentException invalidImage() {
        return new IllegalArgumentException("Choose a valid PNG or JPEG profile picture.");
    }
}
