package com.resqpaw.web;

import com.resqpaw.account.AccountProfilePicture;
import com.resqpaw.account.AccountProfilePictureService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.io.InputStream;

@Controller
public class AccountProfilePictureController {

    private static final MediaType DEFAULT_IMAGE_TYPE = MediaType.parseMediaType("image/svg+xml");
    private final AccountProfilePictureService profilePictureService;

    public AccountProfilePictureController(AccountProfilePictureService profilePictureService) {
        this.profilePictureService = profilePictureService;
    }

    @GetMapping("/account/profile-picture/{accountId}")
    public ResponseEntity<byte[]> profilePicture(
            @PathVariable Long accountId,
            @AuthenticationPrincipal UserDetails userDetails) throws IOException {
        AccountProfilePicture picture = profilePictureService
                .findProfilePicture(accountId, userDetails.getUsername())
                .orElse(null);
        if (picture == null) {
            try (InputStream defaultImage = new ClassPathResource("static/images/profile-placeholder.svg")
                    .getInputStream()) {
                return imageResponse(defaultImage.readAllBytes(), DEFAULT_IMAGE_TYPE);
            }
        }
        return imageResponse(picture.getImageData(), MediaType.parseMediaType(picture.getContentType()));
    }

    @PostMapping("/account/profile-picture")
    public String updateProfilePicture(
            @RequestParam(required = false) MultipartFile picture,
            @RequestParam(defaultValue = "false") boolean returnToProfile,
            @RequestParam(defaultValue = "false") boolean returnToPartnerDashboard,
            @RequestParam(defaultValue = "false") boolean returnToShelterDashboard,
            @RequestParam(defaultValue = "false") boolean returnToResponderDashboard,
            @RequestParam(defaultValue = "false") boolean returnToAdminDashboard,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        String redirectPath = returnToAdminDashboard
                ? "redirect:/admin/dashboard?editProfile=true"
                : returnToShelterDashboard
                ? "redirect:/shelter/dashboard?editProfile=true"
                : returnToResponderDashboard
                ? "redirect:/responder/dashboard?editProfile=true"
                : returnToPartnerDashboard
                ? "redirect:/partner/dashboard?editProfile=true"
                : returnToProfile ? "redirect:/account/profile" : "redirect:/dashboard";
        return saveProfilePicture(picture, userDetails, redirectAttributes, redirectPath);
    }

    @PostMapping("/user/profile-picture")
    public String updateUserProfilePicture(
            @RequestParam(required = false) MultipartFile picture,
            @RequestParam(defaultValue = "false") boolean returnToUserDashboard,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        String redirectPath = returnToUserDashboard
                ? "redirect:/user/dashboard?editProfile=true"
                : "redirect:/user/profile";
        return saveProfilePicture(picture, userDetails, redirectAttributes, redirectPath);
    }

    private String saveProfilePicture(
            MultipartFile picture,
            UserDetails userDetails,
            RedirectAttributes redirectAttributes,
            String redirectPath) {
        try {
            profilePictureService.updateProfilePicture(userDetails.getUsername(), picture);
            redirectAttributes.addFlashAttribute("successMessage", "Your profile picture was updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        } catch (IOException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "We couldn't process that profile picture. Please try again.");
        }
        return redirectPath;
    }

    private ResponseEntity<byte[]> imageResponse(byte[] imageData, MediaType mediaType) {
        return ResponseEntity.ok()
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .contentType(mediaType)
                .body(imageData);
    }
}
