package com.hireperch.resume;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/** Local-volume file store. Keys are generated here, so user input never becomes a path. */
@Component
public class FileStorage {

  private final Path root;

  public FileStorage(StorageProperties props) {
    this.root = Path.of(props.path()).toAbsolutePath().normalize();
    try {
      Files.createDirectories(root);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot create storage directory " + root, e);
    }
  }

  public String save(byte[] bytes, String extension) {
    String key = UUID.randomUUID() + extension;
    try {
      Files.write(resolve(key), bytes);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot store file", e);
    }
    return key;
  }

  public Resource load(String key) {
    return new FileSystemResource(resolve(key));
  }

  public void delete(String key) {
    try {
      Files.deleteIfExists(resolve(key));
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot delete file", e);
    }
  }

  private Path resolve(String key) {
    Path p = root.resolve(key).normalize();
    if (!p.getParent().equals(root)) throw new IllegalArgumentException("Invalid storage key");
    return p;
  }
}
