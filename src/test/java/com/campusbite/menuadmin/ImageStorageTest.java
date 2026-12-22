package com.campusbite.menuadmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.campusbite.common.BusinessException;

/**
 * M4 Menu & Stock Management (owner: Pasha).
 * Upload rules: only JPEG/PNG, at most 2 MB, a new random file name, saved in the folder.
 * @TempDir gives every test an empty temporary folder that JUnit deletes afterwards.
 */
class ImageStorageTest {

    @TempDir
    Path folder;

    @Test
    void pngIsSavedUnderANewRandomName() throws Exception {
        ImageStorage storage = new ImageStorage(folder.toString());
        MockMultipartFile file = new MockMultipartFile("image", "../../evil name.png", "image/png", new byte[] {1, 2, 3});

        String url = storage.store(file);

        assertThat(url).startsWith("/images/").endsWith(".png").doesNotContain("evil");
        String savedName = url.substring("/images/".length());
        assertThat(Files.exists(folder.resolve(savedName))).isTrue();
    }

    @Test
    void otherFileTypesAreRefused() {
        ImageStorage storage = new ImageStorage(folder.toString());
        MockMultipartFile gif = new MockMultipartFile("image", "a.gif", "image/gif", new byte[] {1});
        MockMultipartFile script = new MockMultipartFile("image", "a.html", "text/html", new byte[] {1});

        assertThatThrownBy(() -> storage.store(gif)).isInstanceOf(BusinessException.class).hasMessageContaining("JPEG or PNG");
        assertThatThrownBy(() -> storage.store(script)).isInstanceOf(BusinessException.class);
    }

    @Test
    void filesBiggerThan2MbAreRefused() {
        ImageStorage storage = new ImageStorage(folder.toString());
        MockMultipartFile big = new MockMultipartFile("image", "big.jpg", "image/jpeg", new byte[(int) ImageStorage.MAX_BYTES + 1]);

        assertThatThrownBy(() -> storage.store(big)).isInstanceOf(BusinessException.class).hasMessageContaining("2 MB");
    }

    @Test
    void noFileMeansNoChange() {
        ImageStorage storage = new ImageStorage(folder.toString());

        assertThat(storage.store(null)).isNull();
        assertThat(storage.store(new MockMultipartFile("image", new byte[0]))).isNull();
    }
}
