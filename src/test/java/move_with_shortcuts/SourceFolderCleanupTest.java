/**
 * Created by Davide on 2026-12-01 .
 */
package move_with_shortcuts;


import application.AAppContext;
import dlog.log.Log;
import duser_input_output.AUserInputOutput;
import org.apache.commons.io.FileUtils;
import org.mockito.Mock;
import org.mockito.testng.MockitoTestNGListener;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static application.AAppContext.MAX_VERBOSITY;


// @formatter:off


/**
 * Tests for {@link SourceFolderCleanup}.
 */
@Listeners(MockitoTestNGListener.class)
public class SourceFolderCleanupTest {


  /**
   * The name of this test class.
   */
  private static final String APP_NAME = SourceFolderCleanupTest.class.getSimpleName();
  
  @Mock
  private AUserInputOutput userIO;
  
  private Log screenLog;
  
  private Log userLog;
  
  private Log devLog;
  
  private AAppContext appContext;
  
  private Path tempDir;
  
  
  /**
   * Creates the temporary folder and the logs.
   *
   * @throws IOException If the temporary folder cannot be created.
   */
  @BeforeClass
  void beforeClass() throws IOException {
  
    this.tempDir = Files.createTempDirectory(APP_NAME + "_");
    
    this.screenLog = new Log(APP_NAME + " - screen log"
                           , this.tempDir.resolve("screen-log.LOG").toString(), true);
                           
    this.userLog =   new Log(APP_NAME + " - user log"
                           , this.tempDir.resolve("user-log.LOG").toString(), true);
                           
    this.devLog =    new Log(APP_NAME + " - developer log"
                           , this.tempDir.resolve("dev-log.LOG").toString(), true);
  }
  
  /**
   * Creates the application context for each test.
   */
  @BeforeMethod
  void beforeMethod() {
  
    this.appContext = AppContext.newAppContext(this.userIO, this.screenLog, this.userLog, this.devLog);
    
    this.appContext.currentVerbosity = MAX_VERBOSITY;
  }
  
  /**
   * Closes the logs and deletes the temporary folder.
   *
   * @throws Exception If the logs cannot be closed or the temporary folder cannot be deleted.
   */
  @AfterClass
  void afterClass() throws Exception {
  
    this.appContext.close();
    
    FileUtils.deleteDirectory(this.tempDir.toFile());
  }
  
  
  /**
   * Tests that {@link SourceFolderCleanupPolicy#DELETE_ANCESTORS} removes the whole emptied chain and stops at the
   * first non-empty folder.
   *
   * @throws IOException If the test folders cannot be created.
   */
  @Test
  void deleteAncestorsRemovesTheWholeEmptiedChain() throws IOException {
  
    final File root = newRoot();
    
    final File keep = new File(root, "keep.txt");
    
    Files.writeString(keep.toPath(), "keep");
    
    final File emptied = newChain(root, "a", "b", "c");
    
    SourceFolderCleanup.apply(SourceFolderCleanupPolicy.DELETE_ANCESTORS
                            , new File(emptied, "OldLeaf"), true, this.appContext);
                            
    Assert.assertFalse(emptied.exists());
    
    Assert.assertFalse(new File(root, "a").exists());
    
    Assert.assertTrue(root.exists());
    
    Assert.assertTrue(keep.exists());
  }
  
  /**
   * Tests that {@link SourceFolderCleanupPolicy#DELETE_ANCESTORS} stops at the first non-empty folder.
   *
   * @throws IOException If the test folders cannot be created.
   */
  @Test
  void deleteAncestorsStopsAtTheFirstNonEmptyFolder() throws IOException {
  
    final File root = newRoot();
    
    final File emptied = newChain(root, "a", "b", "c");
    
    Files.writeString(new File(root, "a/b/keep.txt").toPath(), "keep");
    
    SourceFolderCleanup.apply(SourceFolderCleanupPolicy.DELETE_ANCESTORS
                            , new File(emptied, "OldLeaf"), true, this.appContext);
                            
    Assert.assertFalse(emptied.exists());
    
    Assert.assertTrue(new File(root, "a/b").exists());
    
    Assert.assertTrue(new File(root, "a").exists());
  }
  
  /**
   * Tests that {@link SourceFolderCleanupPolicy#DELETE_PARENT} removes only the immediate parent.
   *
   * @throws IOException If the test folders cannot be created.
   */
  @Test
  void deleteParentRemovesOnlyTheImmediateParent() throws IOException {
  
    final File root = newRoot();
    
    final File emptied = newChain(root, "a", "b", "c");
    
    SourceFolderCleanup.apply(SourceFolderCleanupPolicy.DELETE_PARENT
                            , new File(emptied, "OldLeaf"), true, this.appContext);
                            
    Assert.assertFalse(emptied.exists());
    
    Assert.assertTrue(new File(root, "a/b").exists());
    
    Assert.assertTrue(new File(root, "a").exists());
  }
  
  /**
   * Tests that {@link SourceFolderCleanupPolicy#REPORT} deletes nothing.
   *
   * @throws IOException If the test folders cannot be created.
   */
  @Test
  void reportDeletesNothing() throws IOException {
  
    final File root = newRoot();
    
    final File emptied = newChain(root, "a", "b", "c");
    
    SourceFolderCleanup.apply(SourceFolderCleanupPolicy.REPORT, new File(emptied, "OldLeaf"), true, this.appContext);
    
    Assert.assertTrue(emptied.exists());
    
    Assert.assertTrue(new File(root, "a/b").exists());
  }
  
  /**
   * Tests that {@link SourceFolderCleanupPolicy#NONE} deletes nothing.
   *
   * @throws IOException If the test folders cannot be created.
   */
  @Test
  void noneDeletesNothing() throws IOException {
  
    final File root = newRoot();
    
    final File emptied = newChain(root, "a", "b", "c");
    
    SourceFolderCleanup.apply(SourceFolderCleanupPolicy.NONE, new File(emptied, "OldLeaf"), true, this.appContext);
    
    Assert.assertTrue(emptied.exists());
  }
  
  /**
   * Tests that a file move is never cleaned up, even when its folder is left empty.
   *
   * @throws IOException If the test folders cannot be created.
   */
  @Test
  void fileMovesAreIgnored() throws IOException {
  
    final File root = newRoot();
    
    final File emptied = newChain(root, "a", "b", "c");
    
    SourceFolderCleanup.apply(SourceFolderCleanupPolicy.DELETE_ANCESTORS
                            , new File(emptied, "old.txt"), false, this.appContext);
                            
    Assert.assertTrue(emptied.exists());
  }
  
  
  /**
   * Creates a new empty root folder under this test class' temporary folder.
   *
   * @return The new root folder.
   *
   * @throws IOException If the folder cannot be created.
   */
  private File newRoot() throws IOException {
  
    return Files.createTempDirectory(this.tempDir, "case_").toFile();
  }
  
  /**
   * Creates the given folder chain under the given root.
   *
   * @param root The root folder.<br>
   *
   * @param parts The chain components.
   *
   * @return The deepest folder of the chain.
   *
   * @throws IOException If the chain cannot be created.
   */
  private static File newChain(File root, String... parts) throws IOException {
  
    File result = root;
    
    for (final String part : parts) {
    
      result = new File(result, part);
      
      Files.createDirectories(result.toPath());
    }
    return result;
  }
  
}
