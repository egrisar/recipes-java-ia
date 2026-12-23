package com.egrisar.recettes.recipe.service;

import java.util.UUID;

import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.media.service.ImageFiles;
import com.egrisar.recettes.media.service.ImageProcessor;
import com.egrisar.recettes.media.service.ImageStorage;
import com.egrisar.recettes.recipe.domain.Recipe;
import com.egrisar.recettes.recipe.persistence.RecipeRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class RecipePhotoService {

    private final RecipeRepository recipes;
    private final AuthService auth;
    private final ImageProcessor processor;
    private final ImageStorage storage;

    public RecipePhotoService(RecipeRepository recipes, AuthService auth,
                              ImageProcessor processor, ImageStorage storage) {
        this.recipes = recipes;
        this.auth = auth;
        this.processor = processor;
        this.storage = storage;
    }

    @Transactional
    public void setPhoto(UUID ownerPublicId, UUID recipeId, MultipartFile file) {
        Recipe recipe = owned(ownerPublicId, recipeId);
        ImageProcessor.Processed images = processor.process(file);
        String baseKey = ImageFiles.newBaseKey("recipes/" + recipeId);
        storage.put(ImageFiles.full(baseKey), images.full());
        storage.put(ImageFiles.thumb(baseKey), images.thumb());
        String previous = recipe.getPhotoKey();
        recipe.changePhoto(baseKey);
        if (previous != null) {
            storage.delete(ImageFiles.full(previous));
            storage.delete(ImageFiles.thumb(previous));
        }
    }

    @Transactional
    public void removePhoto(UUID ownerPublicId, UUID recipeId) {
        Recipe recipe = owned(ownerPublicId, recipeId);
        String previous = recipe.getPhotoKey();
        if (previous != null) {
            recipe.changePhoto(null);
            storage.delete(ImageFiles.full(previous));
            storage.delete(ImageFiles.thumb(previous));
        }
    }

    @Transactional(readOnly = true)
    public byte[] read(UUID ownerPublicId, UUID recipeId, boolean thumb) {
        Recipe recipe = owned(ownerPublicId, recipeId);
        if (recipe.getPhotoKey() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "IMAGE_NOT_FOUND", "Cette recette n'a pas de photo.");
        }
        String key = thumb ? ImageFiles.thumb(recipe.getPhotoKey()) : ImageFiles.full(recipe.getPhotoKey());
        return storage.get(key);
    }

    private Recipe owned(UUID ownerPublicId, UUID recipeId) {
        User owner = auth.currentUser(ownerPublicId);
        return recipes.findByPublicIdAndOwnerUserId(recipeId, owner.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPE_NOT_FOUND", "Recette introuvable."));
    }
}
