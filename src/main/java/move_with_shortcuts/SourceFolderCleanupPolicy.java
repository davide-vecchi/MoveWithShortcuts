/**
 * Created by Davide on 2026-12-01 .
 */
package move_with_shortcuts;


import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

import java.util.Arrays;

import static dutil.string.TextUtilities.assertNonBlank;
import static dutil.string.TextUtilities.dq;


/**
 * The policies MWS can apply to the source folders that a folder move leaves empty.
 */
enum SourceFolderCleanupPolicy {


  /**
   * Deletes every emptied source folder, stopping at the first non-empty one.
   */
  DELETE_ANCESTORS("delete-ancestors"),
  
  /**
   * Deletes only the immediate parent of the moved folder, when the move left it empty.
   */
  DELETE_PARENT("delete-parent"),
  
  /**
   * Reports the emptied source folders without deleting them.
   */
  REPORT("report"),
  
  /**
   * Leaves the emptied source folders in place without reporting them.
   */
  NONE("none");
  
  /**
   * The identifier used in the configuration file to select this policy.
   */
  @Getter
  private final String id;
  
  
  /**
   * @param id {@link #id}.
   */
  SourceFolderCleanupPolicy(@NotBlank String id) {
  
    this.id = assertNonBlank(id);
  }
  
  
  /**
   * Returns the policy used when no choice is given.
   *
   * @return The default policy.
   */
  static SourceFolderCleanupPolicy defaultPolicy() {
  
    return DELETE_ANCESTORS;
  }
  
  /**
   * Returns the IDs of all the available policies, in declaration order.
   *
   * @return The IDs.
   */
  static String[] ids() {
  
    return Arrays.stream(values()).map(SourceFolderCleanupPolicy::getId).toArray(String[]::new);
  }
  
  /**
   * Returns the policy with the given ID.
   *
   * @param id The ID, matched case-insensitively.
   *
   * @return The policy.
   *
   * @throws IllegalArgumentException If the ID does not name an available policy.
   */
  static SourceFolderCleanupPolicy parse(@NotBlank String id) {
  
    final String trimmedId = id.trim();
    
    return Arrays.stream(values())
                 .filter(policy -> policy.id.equalsIgnoreCase(trimmedId))
                 .findFirst()
                 .orElseThrow(() -> new IllegalArgumentException(
                                                     "Unknown source folder cleanup policy " + dq(id)
                                                   + " ; expected one of " + String.join(", ", ids()) + "."));
  }
  
}
