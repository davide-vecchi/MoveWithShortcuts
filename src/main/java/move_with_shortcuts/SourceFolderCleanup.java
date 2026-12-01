/**
 * Created by Davide on 2026-12-01 .
 */
package move_with_shortcuts;


import application.AAppContext;
import jakarta.validation.constraints.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;

import static dfile.file.FileUtilities.getCanonicalPath;
import static dutil.number.NumberUtilities.ONE_i;
import static dutil.string.TextUtilities.dq;


/**
 * Applies the configured source folder cleanup policy after a folder move.
 */
final class SourceFolderCleanup {


  /**
   * Private constructor to prevent instantiation.
   */
  private SourceFolderCleanup() {}
  
  
  /**
   * Removes, reports or ignores the source folders that the given folder move left empty.
   *
   * @param policy The cleanup policy to apply.<br>
   *
   * @param originalFileOrFolder The folder before the move.<br>
   *
   * @param movedFolder Whether the moved item was a folder; only folder moves are cleaned up.<br>
   *
   * @param appContext The application context used to report the removals and the failures.
   */
  static void apply(@NotNull SourceFolderCleanupPolicy policy, @NotNull File originalFileOrFolder
                  , boolean movedFolder, @NotNull AAppContext appContext) {
                  
    if (movedFolder && policy != SourceFolderCleanupPolicy.NONE) {
    
      File folder = originalFileOrFolder.getParentFile();
      
      boolean first = true;
      
      while (folder != null && folder.exists() && isEmpty(folder) && ! isReparsePoint(folder)) {
      
        if (policy == SourceFolderCleanupPolicy.DELETE_PARENT && ! first) {
        
          break;
        }
        if (policy == SourceFolderCleanupPolicy.REPORT) {
        
          appContext.outUser(ONE_i, "The source folder " + dq(getCanonicalPath(folder))
                                          + " was left empty; consider removing it.");
        }
        else {
        
          remove(folder, appContext);
        }
        first = false;
        
        folder = folder.getParentFile();
      }
    }
  }
  
  /**
   * Deletes the given emptied folder, reporting the removal or the failure.
   *
   * @param folder The emptied folder to delete.<br>
   *
   * @param appContext The application context used to report the removal or the failure.
   */
  private static void remove(@NotNull File folder, @NotNull AAppContext appContext) {
  
    final String folderPath = getCanonicalPath(folder);
    
    try {
    
      Files.delete(folder.toPath());
      
      appContext.outUser(ONE_i, "Removed the emptied source folder " + dq(folderPath) + ".");
    }
    catch (IOException e) {
    
      appContext.warnUser("Could not remove the emptied source folder " + dq(folderPath) + " : "
                                    + e.getLocalizedMessage());
    }
  }
  
  /**
   * Tells whether the given folder contains no entries.
   *
   * @param folder The folder.
   *
   * @return Whether the folder is empty.
   */
  private static boolean isEmpty(@NotNull File folder) {
  
    final String[] children = folder.list();
    
    final boolean result = children != null && children.length == 0;
    
    return result;
  }
  
  /**
   * Tells whether the given folder is a reparse point, such as a symbolic link or a junction, which must never be
   * deleted by the cleanup.
   *
   * @param folder The folder.
   *
   * @return Whether the folder is a reparse point.
   */
  private static boolean isReparsePoint(@NotNull File folder) {
  
    final BasicFileAttributes attributes = readAttributesNoFollow(folder.toPath());
    
    final boolean result = attributes == null || attributes.isSymbolicLink() || attributes.isOther();
    
    return result;
  }
  
  /**
   * Reads the attributes of the given path without following links.
   *
   * @param path The path.
   *
   * @return The attributes, or {@code null} when they cannot be read.
   */
  private static BasicFileAttributes readAttributesNoFollow(@NotNull Path path) {
  
    BasicFileAttributes result;
    
    try {
    
      result = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
    }
    catch (IOException e) {
    
      // When the attributes cannot be read, the caller treats the folder as a link and leaves it in place.
      result = null;
    }
    return result;
  }
  
}
