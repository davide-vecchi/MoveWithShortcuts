/**
 * Created by Davide on 2026-12-01 .
 */
package move_with_shortcuts;


import org.testng.Assert;
import org.testng.annotations.Test;


// @formatter:off


/**
 * Tests for {@link SourceFolderCleanupPolicy}.
 */
public class SourceFolderCleanupPolicyTest {


  /**
   * Tests that the default policy is {@link SourceFolderCleanupPolicy#DELETE_ANCESTORS}.
   */
  @Test
  void defaultPolicyIsDeleteAncestors() {
  
    Assert.assertEquals(SourceFolderCleanupPolicy.defaultPolicy(), SourceFolderCleanupPolicy.DELETE_ANCESTORS);
  }
  
  /**
   * Tests that the IDs are listed in declaration order.
   */
  @Test
  void idsAreInDeclarationOrder() {
  
    Assert.assertEquals(SourceFolderCleanupPolicy.ids()
                      , new String[] { "delete-ancestors", "delete-parent", "report", "none" });
  }
  
  /**
   * Tests that the parse is case-insensitive and trims the given ID.
   */
  @Test
  void parseIsCaseInsensitiveAndTrims() {
  
    Assert.assertEquals(SourceFolderCleanupPolicy.parse(" DELETE-ANCESTORS ")
                      , SourceFolderCleanupPolicy.DELETE_ANCESTORS);
                      
    Assert.assertEquals(SourceFolderCleanupPolicy.parse("Report"), SourceFolderCleanupPolicy.REPORT);
  }
  
  /**
   * Tests that an unknown ID is rejected.
   */
  @Test
  void unknownIdIsRejected() {
  
    Assert.expectThrows(IllegalArgumentException.class, () -> SourceFolderCleanupPolicy.parse("bogus"));
  }
  
}
