package com.egrisar.recettes.account.service;

import java.util.UUID;

import com.egrisar.recettes.account.domain.UserProfile;
import com.egrisar.recettes.account.persistence.UserProfileRepository;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.media.service.ImageFiles;
import com.egrisar.recettes.media.service.ImageProcessor;
import com.egrisar.recettes.media.service.ImageStorage;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfilePhotoService {

    private final AccountService accounts;
    private final UserProfileRepository profiles;
    private final ImageProcessor processor;
    private final ImageStorage storage;

    public ProfilePhotoService(AccountService accounts, UserProfileRepository profiles,
                               ImageProcessor processor, ImageStorage storage) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.processor = processor;
        this.storage = storage;
    }

    @Transactional
    public void setPhoto(UUID ownerPublicId, MultipartFile file) {
        UserProfile profile = accounts.ownProfile(ownerPublicId);
        ImageProcessor.Processed images = processor.process(file);
        String baseKey = ImageFiles.newBaseKey("profiles/" + profile.getUserId());
        storage.put(ImageFiles.full(baseKey), images.full());
        storage.put(ImageFiles.thumb(baseKey), images.thumb());
        String previous = profile.getPhotoKey();
        profile.changePhoto(baseKey);
        if (previous != null) {
            storage.delete(ImageFiles.full(previous));
            storage.delete(ImageFiles.thumb(previous));
        }
    }

    @Transactional
    public void removePhoto(UUID ownerPublicId) {
        UserProfile profile = accounts.ownProfile(ownerPublicId);
        String previous = profile.getPhotoKey();
        if (previous != null) {
            profile.changePhoto(null);
            storage.delete(ImageFiles.full(previous));
            storage.delete(ImageFiles.thumb(previous));
        }
    }

    /** Photo publique de profil : vignette uniquement. */
    @Transactional(readOnly = true)
    public byte[] publicThumb(String pseudo) {
        UserProfile profile = profiles.findByPseudoIgnoreCase(pseudo)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profil introuvable."));
        if (profile.getPhotoKey() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "IMAGE_NOT_FOUND", "Ce profil n'a pas de photo.");
        }
        return storage.get(ImageFiles.thumb(profile.getPhotoKey()));
    }
}
