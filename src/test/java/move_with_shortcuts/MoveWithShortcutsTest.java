/**
 * Created by Davide on 2026-05-09 .
 */
package move_with_shortcuts;

import application.AAppContext;
import dcommandlinearg.DCommandLineSpec;
import dcommandlinearg.OptionSpec;
import dcommandlinearg.ParsedArgs;
import dfile.file.FileUtilities;
import dfile.shortcut.IShortcutUpdater;
import dfile.shortcut.IShortcutsUpdater;
import dfile.shortcut.ShortcutFileNamePolicy;
import dfile.shortcut.WinShortcutUpdater_DeepSeek_NoLibs01;
import dfile.shortcut.WinShortcutUpdater_PS_WSH01;
import dfile.shortcut.WinShortcutUpdater_mslinks;
import dfile.shortcut.WinShortcutsUpdater_OneByOne;
import dfile.shortcut.WinShortcutsUpdater_PSScriptsMulti;
import dlog.log.Log;
import duser_input_output.AUserInputOutput;
import dutil.exception.UserRequestedTermination;
import dutil.exception.exceptions.MissingExternalValueException;
import dutil.exception.exceptions.MissingValueException;
import dutil.value_holder.TwoObjects;
import jakarta.validation.constraints.NotNull;
import mslinks.ShellLink;
import mslinks.ShellLinkException;
import mslinks.ShellLinkHelper;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.testng.MockitoTestNGListener;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.function.Function;

import static application.AAppContext.MAX_VERBOSITY;
import static dfile.file.FileUtilities.calcPath;
import static dfile.file.FileUtilities.checkIsExistingFile;
import static dfile.file.FileUtilities.checkIsExistingFolder;
import static dfile.file.FileUtilities.getCanonicalPath;
import static dfile.file.FileUtilities.getCurrentFolderAsFile;
import static dlog.log.Log.writeLogsHeaders;
import static dutil.exception.ExceptionUtilities.getFullDescriptionWithRootCause;
import static dutil.exception.exceptions.ExceptionSupplier.getExceptionSupplier;
import static dutil.list.ListUtilities.asList;
import static dutil.list.ListUtilities.assertContains;
import static dutil.list.text.TextListUtilities.listToString;
import static dutil.number.NumberUtilities.I;
import static dutil.number.NumberUtilities.ONE_i;
import static dutil.number.NumberUtilities.TWO_I;
import static dutil.number.NumberUtilities.ZERO_i;
import static dutil.number.NumberUtilities.assertNonNegative;
import static dutil.string.TextUtilities.DASH_STR;
import static dutil.string.TextUtilities.NL;
import static dutil.string.TextUtilities.NL2;
import static dutil.string.TextUtilities.NLT;
import static dutil.string.TextUtilities.NLT2;
import static dutil.string.TextUtilities.S;
import static dutil.string.TextUtilities.TAB;
import static dutil.string.TextUtilities.assertNonBlankNorTrimmable;
import static dutil.string.TextUtilities.dq;
import static dutil.string.TextUtilities.surround;
import static dutil.system.OSUtilities.WIN_SHORTCUT_EXTENSION;
import static dutil.system.OSUtilities.setSystemEncodingUTF8;
import static java.lang.Boolean.TRUE;
import static move_with_shortcuts.MoveWithShortcuts.CANCEL_CHARS;
import static org.apache.commons.io.FilenameUtils.EXTENSION_SEPARATOR;
import static org.apache.commons.lang3.StringUtils.EMPTY;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;


// @formatter:off


/**
* Tests for {@link MoveWithShortcutsTest}.
*/
@SuppressWarnings("PublicConstructor")
@Listeners(MockitoTestNGListener.class)
public class MoveWithShortcutsTest {


  private static final String APP_NAME =  MoveWithShortcutsTest.class.getSimpleName();
  
  private static final String APP_DESCR = MoveWithShortcutsTest.class.getName();
  
  /**
   * Each test must run once with each of these instances of {@link IShortcutsUpdater} implementations.
   */
  private List<? extends IShortcutsUpdater> updatersToTest;
  
  @Mock
  private AUserInputOutput mockUserIO;
  
  private Log screenLog;
  
  private Log userLog;
  
  private Log devLog;
  
  private AAppContext mockAppContext;
  
  private Path tempDir;
  
  private int nextTempDirCounter;
  
  /**
   * Function to use to read a shortcut's target and work folder from this test class.<br><br>The {@link
   * TwoObjects} it returns has the shortcut's target in {@link TwoObjects#o1 o1} and the shortcut's work folder
   * in {@link TwoObjects#o2 o2}.
   */
  private final Function<@NotNull File, @NotNull TwoObjects<@NotNull String, @NotNull String>> targetReader =
  
    new Function<>() {
    
      private final @NotNull IShortcutUpdater objThatCanReadShortcuts = WinShortcutUpdater_PS_WSH01.newInstance(
                                                       false, MoveWithShortcutsTest.this.devLog);
      @Override
      public @NotNull TwoObjects<@NotNull String, @NotNull String> apply(@NotNull File file) {
      
        return new TwoObjects<>(this.objThatCanReadShortcuts.readTarget(       file)
                              , this.objThatCanReadShortcuts.readWorkingFolder(file));
      }
  };
  
  
  @BeforeClass
  void beforeClass() throws IOException {
  
    setSystemEncodingUTF8();
    
    this.tempDir = Files.createTempDirectory(MoveWithShortcutsTest.class.getSimpleName() + "_");
    
    this.nextTempDirCounter = ZERO_i;
    
    this.screenLog = new Log(APP_NAME + " - screen log",    APP_NAME + "_screen-log.LOG", true);
    
    this.userLog =   new Log(APP_NAME + " - user log",      APP_NAME + "_user-log.LOG",   true);
    
    this.devLog =    new Log(APP_NAME + " - developer log", APP_NAME + "_dev-log.LOG", true);
    
    writeLogsHeaders(this.screenLog, this.userLog, this.devLog, APP_NAME, APP_DESCR);
  }
  
  @AfterClass
  void afterClass() throws Exception {
  
    this.mockAppContext.close();
    
    this.tempDir.toFile().deleteOnExit();
    
    FileUtils.deleteDirectory(this.tempDir.toFile());
  }
  
  @BeforeMethod
  void beforeMethod() {
  
    lenient().when(this.mockUserIO.outChars( anyString())).thenAnswer(i -> i.getArgument(0));
    
    lenient().when(this.mockUserIO.warnChars(anyString())).thenAnswer(i -> i.getArgument(0));
    
    this.mockAppContext = AppContext.newAppContext(this.mockUserIO, this.screenLog, this.userLog, this.devLog);
    
    this.mockAppContext.currentVerbosity = MAX_VERBOSITY;
    
    //noinspection deprecation
    this.updatersToTest = asList(
    
                     WinShortcutsUpdater_PSScriptsMulti.newInstance(this.mockAppContext)
                     
                               , WinShortcutsUpdater_OneByOne      .newInstance(
                                 WinShortcutUpdater_PS_WSH01.newInstance(
                                                                    false, this.devLog)
                                 , CANCEL_CHARS , this.mockAppContext)
                                 
                               , WinShortcutsUpdater_OneByOne      .newInstance(
                                 WinShortcutUpdater_DeepSeek_NoLibs01.newInstance(
                                                                                             false, this.devLog)
                                 , CANCEL_CHARS , this.mockAppContext)
                                 
                               , WinShortcutsUpdater_OneByOne      .newInstance(
                                 WinShortcutUpdater_mslinks.newInstance(this.devLog)
                                 , CANCEL_CHARS , this.mockAppContext));
  }
  
  @AfterMethod
  void afterMethod() {
  
    // Commented out because the tmpTestExecute01 folder must be deleted only if the test succeeds, to allow for its
    // inspection if the test fails. So this deletion is done by the test method itself if it completes.
    //
    //    deleteTmpTestExecute01Path();
    
    this.updatersToTest = null;
  }
  
  // ====== Construction ======
  
  @Test
  void factoryReturnsNonNullInstance() {
  
    this.devLog.log("factoryReturnsNonNullInstance()" + NL);
    
    Assert.assertNotNull(MoveWithShortcuts.newInstance(this.mockAppContext));
  }
  
  @SuppressWarnings("DataFlowIssue")
  @Test
  void factoryThrowsOnNullContext() {
  
    this.devLog.log("factoryReturnsNonNullInstance()" + NL);
    
    Assert.expectThrows(MissingValueException.class, () -> MoveWithShortcuts.newInstance(
                                                                                                    null));
  }
  
  // ====== Cancel scenarios (mock userIO only) ======
  
  @Test
  void cancelAtFirstPrompt() {
  
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("cancelAtFirstPrompt() with " + u + NL);
      
      // 5.1 : Check OS is Windows → passes
      // 5.2 : in() returns null (cancel)
      // → UserRequestedTermination
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(null);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      Assert.expectThrows(amp(u), UserRequestedTermination.class, () -> app.run(u));
    }
  }
  
  @Test
  void cancelAtSecondPrompt() throws IOException {
  
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("cancelAtSecondPrompt() with " + u + NL);
      
      // 5.2 : existing path → temp file exists
      // 5.3 : in() returns null (cancel at new name)
      // → UserRequestedTermination
      
      final File existingFile = Files.createTempFile(newTempSubfolder(true), "cancel2_", EXTENSION_SEPARATOR + "txt").toFile();
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(existingFile))
               .thenReturn(null);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      Assert.expectThrows(amp(u), UserRequestedTermination.class, () -> app.run(u));
    }
  }
  
  @Test
  void cancelAtThirdPrompt() throws IOException {
  
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("cancelAtThirdPrompt() with " + u + NL);
      
      // 5.2 : existing path → temp file
      // 5.3 : new name → any string
      // 5.4 : in() returns null (cancel at search path)
      // → UserRequestedTermination
      
      final File existingFile = Files.createTempFile(newTempSubfolder(true), "cancel3_", EXTENSION_SEPARATOR + "txt").toFile();
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(existingFile))
               .thenReturn("renamed_file.txt")
               .thenReturn(null);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      Assert.expectThrows(amp(u), UserRequestedTermination.class, () -> app.run(u));
    }
  }
  
  // ====== Invalid input scenarios ======
  
  @Test
  void nonExistentSourceFile() throws IOException {
  
    // 5.2 : in() returns a non-existent path (parent folder exists but file in it does not) for original and also for
    //       destination → MissingExternalValueException
    
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("nonExistentSourceFile() with " + u + NL);
      
      final String nonExistentOriginal =    getCanonicalPath(new File(
                                                                      newTempSubfolder(true).toFile()
                                                                    , "does_not_exist1.txt"));
                                                                    
      Assert.assertTrue( new File(nonExistentOriginal).getParentFile().exists(), amp(u) + "Invalid test prerequisite, " + dq(getCanonicalPath(new File(nonExistentOriginal).getParentFile())) + " was not created.");
      
      Assert.assertFalse(new File(nonExistentOriginal).exists(), amp(u) + "Invalid test prerequisite, file " + dq(getCanonicalPath(new File(nonExistentOriginal))) + " exists.");
      
      final String nonExistentDestination = getCanonicalPath(new File(
                                                                               new File(nonExistentOriginal).getParentFile()
                                                                      , "does_not_exist2.txt"));
                                                                      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(nonExistentOriginal, nonExistentDestination);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      Assert.expectThrows(amp(u), MissingExternalValueException.class, () -> app.run(u));
    }
  }
  
  @Test
  void nonExistentSourceFolder() throws IOException {
  
    // 5.2 : in() returns a non-existent path (parent folder does not exist)
    // → MissingExternalValueException
    
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("nonExistentSourceFolder() with " + u + NL);
      
      final String nonExistentOriginal =    getCanonicalPath(new File(
                                                                          newTempSubfolder(false).toFile()
                                                                         , "not_even_the_parent_folder_exists.txt"));
                                                                         
      Assert.assertFalse(new File(nonExistentOriginal).exists(), amp(u) + "Invalid test prerequisite, folder " + dq(getCanonicalPath(new File(nonExistentOriginal))) + " exists.");
      
      final String nonExistentDestination = getCanonicalPath(new File(
                                                                          new File(nonExistentOriginal).getParentFile()
                                                                         , "not_even_the_parent_folder_exists2.txt"));
                                                                         
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(nonExistentOriginal, nonExistentDestination);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      Assert.expectThrows(amp(u), MissingExternalValueException.class, () -> app.run(u));
    }
  }
  
  @Test
  void searchPathIsFile() throws IOException {
  
    // 5.2 : existing path → temp dir
    // 5.3 : new name → any string
    // 5.4 : search dir → a file, not a folder
    // → InvalidPathException
    
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("searchPathIsFile() with " + u + NL);
      
      final File existingDir = Files.createTempDirectory(newTempSubfolder(true), "searchTest_").toFile();
      
      final File aFile = Files.createTempFile(existingDir.getParentFile().toPath(), "notADir_", EXTENSION_SEPARATOR + "txt").toFile();
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(existingDir))
               .thenReturn("renamed")
               .thenReturn(getCanonicalPath(aFile));
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      Assert.expectThrows(amp(u), InvalidPathException.class, () -> app.run(u));
    }
  }
  
  // ====== Integration: file system operations ======
  
  @Test
  void renameFile() throws Throwable {
  
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("renameFile() with " + u + NL);
      
      // Full happy path: rename a real file
      
      final File srcFile = Files.createTempFile(newTempSubfolder(true), "src_", EXTENSION_SEPARATOR + "txt").toFile();
      
      Files.writeString(srcFile.toPath(), "test content");
      
      final File searchDir = Files.createTempDirectory(srcFile.getParentFile().toPath(), "lnkSearch_").toFile();
      
      final File destinationFileOrFolder = new File(srcFile.getParentFile(), "renamed_file" + EXTENSION_SEPARATOR + "txt");
      
      final String verbosity = S(MAX_VERBOSITY);
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(srcFile))
               .thenReturn(getCanonicalPath(destinationFileOrFolder))
               .thenReturn(getCanonicalPath(searchDir))
               .thenReturn(verbosity);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      runApp(app, u);
      
      Assert.assertFalse(srcFile.exists(), amp(u) + "Source file should have been renamed");
      
      Assert.assertTrue(destinationFileOrFolder.exists(), amp(u) + "New file should exist");
      
      Assert.assertEquals(Files.readString(destinationFileOrFolder.toPath()), "test content", amp(u));
    }
  }
  
  @Test
  void renameFolder() throws Throwable {
  
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("renameFolder() with " + u + NL);
      
      final File srcFolder = Files.createTempDirectory(newTempSubfolder(true), "srcFolder_").toFile();
      
      final File innerFile = new File(srcFolder, "inner" + EXTENSION_SEPARATOR + "txt");
      
      Files.writeString(innerFile.toPath(), "inner content");
      
      final File searchDir = Files.createTempDirectory(srcFolder.getParentFile().toPath(), "lnkSearch2_").toFile();
      
      final File newFolder = new File(srcFolder.getParentFile(), "renamed_folder");
      
      final String verbosity = S(MAX_VERBOSITY);
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(srcFolder))
               .thenReturn(getCanonicalPath(newFolder))
               .thenReturn(getCanonicalPath(searchDir))
               .thenReturn(verbosity);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      runApp(app, u);
      
      Assert.assertFalse(srcFolder.exists(), amp(u) + "Source folder should have been renamed");
      
      Assert.assertTrue(newFolder.exists(), amp(u) + "New folder should exist");
      
      Assert.assertTrue(newFolder.isDirectory(), amp(u));
      
      Assert.assertTrue(new File(newFolder, "inner" + EXTENSION_SEPARATOR + "txt").exists(), amp(u));
    }
  }
  
  /**
   * Tests that moving a folder across different parent chains does not leave the emptied source folders behind.
   *
   * @throws Throwable If the move fails.
   */
  @Test
  void moveFolderAcrossParentChains() throws Throwable {
  
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("moveFolderAcrossParentChains() with " + u + NL);
      
      // General case: every intermediate component changes, so the move empties the whole OLD chain.
      
      final File root = Files.createTempDirectory(newTempSubfolder(true), "moveChains_").toFile();
      
      final File oldLeaf = new File(root, calcPath("SameRoot", "OLDaaa", "OLDbbb", "OldLeaf"));
      
      Files.createDirectories(oldLeaf.toPath());
      
      Files.writeString(new File(oldLeaf, "inner" + EXTENSION_SEPARATOR + "txt").toPath(), "inner content");
      
      final File newLeaf = new File(root, calcPath("SameRoot", "NEWaaa", "NEWbbb", "NewLeaf"));
      
      final File searchDir = Files.createDirectory(root.toPath().resolve("search")).toFile();
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(oldLeaf))
               .thenReturn(getCanonicalPath(newLeaf))
               .thenReturn(getCanonicalPath(searchDir))
               .thenReturn(S(MAX_VERBOSITY));
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      runApp(app, u);
      
      Assert.assertFalse(oldLeaf.exists(), amp(u) + "Source folder should have been moved");
      
      Assert.assertTrue(new File(newLeaf, "inner" + EXTENSION_SEPARATOR + "txt").exists(), amp(u));
      
      Assert.assertFalse(oldLeaf.getParentFile().exists()
                       , amp(u) + "The intermediate folder emptied by the move should not be left behind : "
                                  + oldLeaf.getParentFile().getPath());
                                  
      Assert.assertFalse(oldLeaf.getParentFile().getParentFile().exists()
                       , amp(u) + "The top folder emptied by the move should not be left behind : "
                                  + oldLeaf.getParentFile().getParentFile().getPath());
    }
  }
  
  @Test
  void createParentDirs() throws Throwable {
  
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("createParentDirs() with " + u + NL);
      
      // New path has a parent that does not exist yet
      
      final File srcFile = Files.createTempFile(newTempSubfolder(true), "srcParent_", EXTENSION_SEPARATOR + "txt").toFile();
      
      Files.writeString(srcFile.toPath(), "parent test");
      
      final File searchDir = Files.createTempDirectory(srcFile.getParentFile().toPath(), "lnkSearch3_").toFile();
      
      final File destinationFileOrFolder = new File(srcFile.getParentFile(), calcPath("newParent/sub/renamed") + EXTENSION_SEPARATOR + "txt");
      
      final String verbosity = S(MAX_VERBOSITY);
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(srcFile))
               .thenReturn(getCanonicalPath(destinationFileOrFolder))
               .thenReturn(getCanonicalPath(searchDir))
               .thenReturn(verbosity);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      runApp(app, u);
      
      Assert.assertFalse(srcFile.exists(), amp(u) + "Source file should have been renamed");
      
      Assert.assertTrue(destinationFileOrFolder.exists(), amp(u) + "New file should exist");
      
      Assert.assertEquals(Files.readString(destinationFileOrFolder.toPath()), "parent test", amp(u));
    }
  }
  
  @SuppressWarnings("deprecation")
  @Test
  void matchingLinkUpdated() throws Throwable {
  
    remove__WinShortcutsUpdater_OneByOne__HavingShortcutUpdater(WinShortcutUpdater_DeepSeek_NoLibs01.class);
    
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("matchingLinkUpdated() with " + u + NL);
      
      // Create a .lnk that points to the source file, verify it's updated
      
      final File srcFile = Files.createTempFile(newTempSubfolder(true), "lnkSrc_", EXTENSION_SEPARATOR + "txt").toFile();
      
      Files.writeString(srcFile.toPath(), "lnk test");
      
      final File searchDir = Files.createTempDirectory(srcFile.getParentFile().toPath(), "lnkSearch4_").toFile();
      
      final File lnkFile = new File(searchDir, "shortcut" + WIN_SHORTCUT_EXTENSION);
      
      ShellLink.createLink(getCanonicalPath(srcFile)).saveTo(getCanonicalPath(lnkFile));
      
      final File destinationFileOrFolder = new File(srcFile.getParentFile(), "lnk_renamed" + EXTENSION_SEPARATOR + "txt");
      
      final String verbosity = S(MAX_VERBOSITY);
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(srcFile))
               .thenReturn(getCanonicalPath(destinationFileOrFolder))
               .thenReturn(getCanonicalPath(searchDir))
               .thenReturn(verbosity);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      runApp(app, u);
      
      Assert.assertTrue(destinationFileOrFolder.exists(), amp(u) + "New file should exist");
      
      final ShellLink updatedLnk = new ShellLink(lnkFile);
      
      Assert.assertEquals(updatedLnk.resolveTarget(), getCanonicalPath(destinationFileOrFolder), amp(u));
    }
  }
  
  @Test
  void nonMatchingLinkUntouched() throws Throwable {
  
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("nonMatchingLinkUntouched() with " + u + NL);
      
      // Create a .lnk pointing to a different file (not the one being renamed)
      
      final File srcFile = Files.createTempFile(newTempSubfolder(true), "otherSrc_", EXTENSION_SEPARATOR + "txt").toFile();
      
      Files.writeString(srcFile.toPath(), "other");
      
      final File otherFile = Files.createTempFile(srcFile.getParentFile().toPath(), "otherTarget_", EXTENSION_SEPARATOR + "txt").toFile();
      
      final File searchDir = Files.createTempDirectory(srcFile.getParentFile().toPath(), "lnkSearch5_").toFile();
      
      final File lnkFile = new File(searchDir, "other" + WIN_SHORTCUT_EXTENSION);
      
      ShellLink.createLink(getCanonicalPath(otherFile)).saveTo(getCanonicalPath(lnkFile));
      
      final File destinationFileOrFolder = new File(srcFile.getParentFile(), "other_renamed" + EXTENSION_SEPARATOR + "txt");
      
      final String verbosity = S(MAX_VERBOSITY);
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(srcFile))
               .thenReturn(getCanonicalPath(destinationFileOrFolder))
               .thenReturn(getCanonicalPath(searchDir))
               .thenReturn(verbosity);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      runApp(app, u);
      
      // The .lnk should still point to the other file
      
      final ShellLink unchangedLnk = new ShellLink(lnkFile);
      
      Assert.assertEquals(unchangedLnk.resolveTarget(), getCanonicalPath(otherFile), amp(u));
    }
  }
  
  @Test
  void corruptedLinkSkipped() throws Throwable {
  
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("corruptedLinkSkipped() with " + u + NL);
      
      // A corrupted .lnk should be skipped with a warning
      
      final File originalFile = Files.createTempFile(newTempSubfolder(true), "corruptSrc_", EXTENSION_SEPARATOR + "txt").toFile();
      
      Files.writeString(originalFile.toPath(), "corrupt");
      
      final File searchFolder = Files.createTempDirectory(originalFile.getParentFile().toPath(), "lnkSearch6_").toFile();
      
      final File corruptedLnk = new File(searchFolder, "bad" + WIN_SHORTCUT_EXTENSION);
      
      Files.writeString(corruptedLnk.toPath(), "this is not a valid shortcut");
      
      final File destinationFile = new File(originalFile.getParentFile(), "corrupt_renamed" + EXTENSION_SEPARATOR + "txt");
      
      final String verbosity = S(MAX_VERBOSITY);
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn(getCanonicalPath(originalFile))
               .thenReturn(getCanonicalPath(destinationFile))
               .thenReturn(getCanonicalPath(searchFolder))
               .thenReturn(verbosity);
               
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      runApp(app, u);
      
      Assert.assertTrue(destinationFile.exists(), amp(u) + "Rename should complete despite corrupted " + WIN_SHORTCUT_EXTENSION);
    }
  }
  
  /** TODO @@@ ADD a shortcut in "sub2-to-move\", which also points to PointedToAndToMove.txt, and verify its target after it has been moved because it was in "sub2-to-move\".<br><br>
   *
   *
   * Tests {@link MoveWithShortcuts#execute(File, TwoObjects, File, IShortcutsUpdater)} as follows :<ul>
   *
   * <li> 1) Under {@code src\test\resources\} creates subfolders :<ol>
   *         <li>{@code testExecute01\sub1\sub2-to-move\sub3-with-file\sub4\}.</li>
   *         <li>{@code testExecute01\sub1\sub2a-to-stay\}.</li>
   *         <li>{@code testExecute01\subA\subBToReceiveMoved\}.</li></ol></li>
   *
   * <li> 2) Creates 2 files as follows :<ol>
   *         <li>In {@code sub3-with-file} folder creates file {@code PointedToAndToMove.txt}.</li>
   *         <li>In {@code sub2a-to-stay}  folder creates file {@code PointedToAndToStay.txt}.</li></ol>
   *
   *         <ul><li>So the tree under {@code src\test\resources\} will be :<pre>
   *                 | testExecute01\
   *                 | --- sub1\
   *                 | --- --- sub2-to-move\
   *                 | --- --- --- sub3-with-file\
   *                 | --- --- --- --- PointedToAndToMove.txt
   *                 | --- --- --- --- sub4\
   *                 | --- --- sub2a-to-stay\
   *                 | --- --- --- PointedToAndToStay.txt
   *                 | --- subA\
   *                 | --- --- subBToReceiveMoved\
   *                 | --- PointedToAndToMove.txt.lnk
   *                 | --- PointedToAndToStay.txt.lnk
   *                 | --- sub2-to-move.lnk
   *                 | --- sub3-with-file.lnk
   *                 | --- sub4.lnk</pre></li></ul></li>
   *
   * <li> 3) Verifies the 5 test prerequisites that :<ul>
   *
   *         <li>1) A shortcut named {@code PointedToAndToMove.txt.lnk} exists in {@code testExecute01\} having file {@code
   *                tmpTestExecute01\sub1\sub2-to-move\sub3-with-file\PointedToAndToMove.txt} as target.</li>
   *
   *         <li>2) A shortcut named {@code PointedToAndToStay.txt.lnk} exists in {@code testExecute01\} having file {@code
   *                tmpTestExecute01\sub1\sub2a-to-stay\PointedToAndToStay.txt} as target.</li>
   *
   *         <li>3) A shortcut named {@code sub2-to-move.lnk} exists in {@code testExecute01\} having folder {@code
   *                tmpTestExecute01\sub1\sub2-to-move} as target.</li>
   *
   *         <li>4) A shortcut named {@code sub3-with-file.lnk} exists in {@code testExecute01\} having folder {@code
   *                tmpTestExecute01\sub1\sub2-to-move\sub3-with-file} as target.</li>
   *
   *         <li>5) A shortcut named {@code sub4.lnk} exists in {@code testExecute01\} having folder {@code sub4} as
   *                target.</li></ul></li>
   *
   * <li> 4) Invokes {@link MoveWithShortcuts#execute(File, TwoObjects, File, IShortcutsUpdater) the tested method},
   *         passing to it :<ul>
   *
   *         <li>1) Folder {@code testExecute01\sub1\sub2-to-move\} as the file / folder to rename / move ({@code
   *                originalFileOrFolder} param).</li>
   *
   *         <li>2) Folder {@code testExecute01\subA\subBToReceiveMoved\sub2-moved\} as the destination file / folder of
   *                the rename / move ({@code destinationFileOrFolder} param), which is thus expected to get created.</li>
   *
   *         <li>3) Folder {@code testExecute01\} as the folder under which to recursively search for shortcuts having as
   *                target the absoulte path of file {@code
   *                testExecute01\sub1\sub2-to-move\sub3-with-file\PointedToAndToMove.txt} ({@code searchFolder} param).</li></ul>
   *
   *         <ul><li>Now the tree must have become :<pre>
   *                 | testExecute01\
   *                 | --- sub1\
   *                 | --- --- sub2a-to-stay\
   *                 | --- --- --- PointedToAndToStay.txt
   *                 | --- subA\
   *                 | --- --- subBToReceiveMoved\
   *                 | --- --- --- sub2-moved\
   *                 | --- --- --- --- sub3-with-file\
   *                 | --- --- --- --- --- PointedToAndToMove.txt
   *                 | --- --- --- --- --- sub4\
   *                 | --- PointedToAndToMove.txt.lnk
   *                 | --- PointedToAndToStay.txt.lnk
   *                 | --- sub2-to-move.lnk
   *                 | --- sub3-with-file.lnk
   *                 | --- sub4.lnk</pre></li></ul></li>
   *
   * <li> 5) Verifies that now the folder {@code sub2-to-move\} no longer exists under folder {@code testExecute01\sub1\}
   *         and now exists as {@code testExecute01\subA\subBToReceiveMoved\sub2-moved\} .</li>
   *
   * <li> 6) Verifies that folder {@code sub2a-to-stay\} still exists under {@code testExecute01\sub1\} and it still
   *         contains file "PointedToAndToStay.txt".</li>
   *
   * <li> 7) Verifies that folder {@code sub2-moved\sub3-with-file\} now exists under {@code testExecute01\subA\subBToReceiveMoved\} and
   *         contains file "PointedToAndToMove.txt".</li>
   *
   * <li> 8) Verifies that the 4 shortcuts that were originally pointing to moved / renamed files / folders now point to
   *         the new locations :<ul>
   *
   *         <li>1) Now the target of shortcut file {@code testExecute01\PointedToAndToMove.txt.lnk} has become the
   *                absoulte path of
   *                {@code testExecute01\subA\subBToReceiveMoved\sub2-moved\sub3-with-file\PointedToAndToMove.txt}.</li>
   *
   *         <li>2) Now the target of shortcut file {@code testExecute01\sub4.lnk} has become the absoulte path of {@code
   *                testExecute01\subA\subBToReceiveMoved\sub2-moved\sub3-with-file\sub4\}.</li>
   *
   *         <li>3) Now the target of shortcut file {@code testExecute01\sub3-with-file.lnk} has become the absoulte
   *                path of {@code testExecute01\subA\subBToReceiveMoved\sub2-moved\sub3-with-file\}.</li>
   *
   *         <li>4) Now the target of shortcut file {@code testExecute01\sub2-to-move.lnk} has become the absoulte path
   *                of {@code testExecute01\subA\subBToReceiveMoved\sub2-moved\}.</li></ul></li>
   *
   * <li> 9) Verifies that the target of shortcut file {@code testExecute01\PointedToAndToStay.txt.lnk} is still the
   *         absoulte path of {@code testExecute01\sub1\sub2a-to-stay\PointedToAndToStay.txt}.</li>
   *
   * <li>10) For cleanup, deletes the folders {@code sub1} and {@code subA} that were created under {@code testExecute01\}.</li></ul>
   */
  @SuppressWarnings("deprecation")
  @Test
  void testExecute01() throws IOException, UserRequestedTermination {
  
    remove__WinShortcutsUpdater_OneByOne__HavingShortcutUpdater(WinShortcutUpdater_DeepSeek_NoLibs01.class);
    
    // : This test checks that a file move also remaps the work folder ("Start in") of the shortcuts whose target was
    //   remapped. WinShortcutUpdater_mslinks updates the target only, so it cannot pass step 8.1b yet; see its class
    //   javadoc for the limitation (MWS-0043) :
    remove__WinShortcutsUpdater_OneByOne__HavingShortcutUpdater(WinShortcutUpdater_mslinks.class);
    
    for (final IShortcutsUpdater u : this.updatersToTest) {
    
      this.devLog.log("testExecute01() with " + u + NL);
      
      lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
               .thenReturn("y");
               
      // 1 : Under "src\test\resources\" create subfolders :
      //
      //     1 : "testExecute01\sub1\sub2-to-move\sub3-with-file\sub4\".
      //
      //     2 : "testExecute01\sub1\sub2a-to-stay\".
      //
      //     3 : "testExecute01\subA\subBToReceiveMoved\".
      
      final Path testExecute01 = createTmpTestExecute01Path();
      
      final String sTmp = checkIsExistingFolder(testExecute01.toFile());
      
      Assert.assertNull(sTmp, amp(u) + "Step 1 : Test prerequisite not satisfied : a folder named "
                                               + dq(testExecute01.getFileName().toString()) + NL
                                               + "must exist in folder "
                                               + dq(testExecute01.getParent().toAbsolutePath().toString()) + NL
                                               + "(" + sTmp + ").");
                                               
      final Path sub1 = Files.createDirectories(Path.of(testExecute01.toString()
                                                         , "sub1"));
                                                         
      final Path sub2ToMove = Files.createDirectories(Path.of(sub1.toString()
                                                               , "sub2-to-move"));
                                                               
      Path sub3WithFile = Files.createDirectories(Path.of(sub2ToMove.toString()
                                                           , "sub3-with-file"));
                                                           
      final Path sub4 = Path.of(sub3WithFile.toString(), "sub4");
      
      Files.createDirectories(sub4);
      
      final Path sub2aToStay = Files.createDirectories(Path.of(sub1.toString()
                                                                , "sub2a-to-stay"));
                                                                
      final Path subBToReceiveMoved = Files.createDirectories(Path.of(testExecute01.toString()
                                                                        , "subA", "subB-to-receive-moved"));
      // 2 : Create 2 files as follows :
      //
      //   1 : In "sub3-with-file" folder create file "PointedToAndToMove.txt".
      //
      //   2 : In "sub2a-to-stay"  folder create file "PointedToAndToStay.txt".
      
      Path pointedToAndToMove = Files.createFile(Path.of(sub3WithFile.toString()
                                                           , "PointedToAndToMove.txt"));
                                                           
      final Path pointedToAndToStayFile = Path.of(sub2aToStay.toString(), "PointedToAndToStay.txt");
      
      final Path pointedToAndToStay = Files.createFile(pointedToAndToStayFile);
      
      // 3 : Create the 5 shortcuts to satisfy the 5 test prerequisites that :
      //
      //   3.1 : A shortcut named "PointedToAndToMove.txt.lnk" exists in "testExecute01\" having file
      //         "PointedToAndToMove.txt" as target :
      //
      
      final Path shortcutToFileToMove = Path.of(testExecute01.toString(), "PointedToAndToMove.txt.lnk");
      
      Assert.assertNull(createShortcut(shortcutToFileToMove,       pointedToAndToMove
                                               , sub3WithFile.toString(), "Step 3.1"));
                                               
      assertShortcutToPathExists(shortcutToFileToMove, pointedToAndToMove
             , sub3WithFile.toString()
      , "Step 3.1a : Test prerequisite not satisfied"
      ,"Step 3.1b : Test prerequisite not satisfied");
      
      //
      //   3.2 : A shortcut named "PointedToAndToStay.txt.lnk" exists in "testExecute01\" having file
      //         "PointedToAndToStay.txt" as target and empty working dir. :
      
      final Path shortcutToFileToStay = Path.of(testExecute01.toString(), "PointedToAndToStay.txt.lnk");
      
      final String pointedToAndToStayWorkingDir = EMPTY;
      
      Assert.assertNull(createShortcut(shortcutToFileToStay,            pointedToAndToStay
                                               , pointedToAndToStayWorkingDir, "Step 3.2"));
                                               
      assertShortcutToPathExists(shortcutToFileToStay, pointedToAndToStay
             , pointedToAndToStayWorkingDir
      , "Step 3.2a : Test prerequisite not satisfied"
      ,"Step 3.2b : Test prerequisite not satisfied");
      
      //   3.3 : A shortcut named "sub2-to-move.lnk" exists in "testExecute01\" having folder
      //         "tmpTestExecute01\sub1\sub2-to-move" as target and empty working dir. :
      
      final Path shortcutTo_sub2ToMove = Path.of(testExecute01.toString(), "sub2-to-move.lnk");
      
      Assert.assertNull(createShortcut(shortcutTo_sub2ToMove, sub2ToMove
                                               , EMPTY,              "Step 3.3"));
                                               
      assertShortcutToPathExists(shortcutTo_sub2ToMove, sub2ToMove, EMPTY
      , "Step 3.3a : Test prerequisite not satisfied"
      ,"Step 3.3b : Test prerequisite not satisfied: the shortcut file "
                                 + dq(shortcutTo_sub2ToMove.toAbsolutePath().toString()) + NL
                                 + "does not have the expected target.");
                                 
      //   3.4 : A shortcut named "sub3-with-file.lnk" exists in "testExecute01\" having folder
      //         "tmpTestExecute01\sub1\sub2-to-move\sub3-with-file" as target and empty working dir. :
      
      final Path shortcutTo_sub3WithFile = Path.of(testExecute01.toString(), "sub3-with-file.lnk");
      
      Assert.assertNull(createShortcut(shortcutTo_sub3WithFile, sub3WithFile
                                               , EMPTY,                "Step 3.4"));
                                               
      assertShortcutToPathExists(shortcutTo_sub3WithFile, sub3WithFile, EMPTY
      , "Step 3.4a : Test prerequisite not satisfied"
      ,"Step 3.4b : Test prerequisite not satisfied: the shortcut file "
                                 + dq(shortcutTo_sub3WithFile.toAbsolutePath().toString()) + NL
                                 + "does not have the expected target.");
                                 
      //   3.5 : A shortcut named "sub4.lnk" exists in "testExecute01" having folder "sub4" as target and as working dir. :
      
      final Path shortcutTo_sub4 = Path.of(testExecute01.toString(), "sub4.lnk");
      
      Assert.assertNull(createShortcut(shortcutTo_sub4,    sub4
                                               , sub4.toString(), "Step 3.5."));
                                               
      assertShortcutToPathExists(shortcutTo_sub4, sub4, sub4.toString()
      , "Step 3.5a : Test prerequisite not satisfied"
      ,"Step 3.5b : Test prerequisite not satisfied: the shortcut file "
                                 + dq(shortcutTo_sub4.toAbsolutePath().toString()) + NL
                                 + "does not have the expected target.");
                                 
      // 4 : Invoke the tested method, to make it :
      //
      //    - make folder "testExecute01\sub1\sub2-to-move\" become "testExecute01\subA\subBToReceiveMoved\sub2-moved\";
      //
      //    - recursively search folder "testExecute01\" for shortcuts having as target the absoulte path of file
      //      "testExecute01\sub1\sub2-to-move\sub3-with-file\PointedToAndToMove.txt";
      //
      //    - find shortcut "testExecute01\PointedToAndToMove.txt.lnk";
      //
      //    - update its target,
      //      from "testExecute01\sub1\sub2-to-move\sub3-with-file\PointedToAndToMove.txt"
      //      to   "testExecute01\subA\subBToReceiveMoved\sub2-moved\sub3-with-file\PointedToAndToMove.txt"
      //  :
      
      final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
      
      app.askBeforeProcessingShortcuts = false;
      
      final Path subA =      Path.of(testExecute01.toString(), "subA");
      
      final Path sub2moved = Path.of(subA.toString(), "subB-to-receive-moved", "sub2-moved");
      
      executeApp(app, sub2ToMove.toFile(), new TwoObjects<>(
                                                                                      sub2moved. toFile(), TRUE)
                           , testExecute01.toFile(), u);
                           
      // 5 : Verify that now the folder "sub2-to-move\" no longer exists under folder "testExecute01\sub1\" and now exists
      //     as "testExecute01\subA\subBToReceiveMoved\sub2-moved\" :
      
      Assert.assertFalse(sub2ToMove.toFile().exists()
                         , amp(u) + "Step 5a : The folder to move (" + dq(sub2ToMove.toString())
                                  + ")" + NL + "still exists. That is wrong, it should have been moved to become "
                                  + dq(sub2moved.toString()) + ".");
                                  
      Assert.assertTrue(sub2moved.toFile().exists()
                        , amp(u) + "Step 5b : The supposedly moved folder (" + dq(sub2moved.toString()) + ") does not exist." + NL
                                 + "That is wrong, folder " + dq(sub2ToMove.toString()) + NL + " should have been moved to become that.");
                                 
      // 6 : Verify that folder "sub2a-to-stay" still exists under "testExecute01\sub1\" and it still contains file
      //     "PointedToAndToStay.txt" :
      
      Assert.assertTrue(sub2aToStay.toFile().exists()
                        , amp(u) + "Step 6a : The folder " + dq(sub2aToStay.toString()) + NL
                                 + "no longer exists. That is wrong, it should have not been moved or deleted.");
                                 
      Assert.assertTrue(pointedToAndToStay.toFile().exists()
                        , amp(u) + "Step 6b : The folder " + dq(sub2aToStay.toString()) + NL
                                 + "no longer contains file " + dq(sub2aToStay.toString()) + NL
                                 + ". That is wrong, it should have not been moved or deleted.");
                                 
      // 7 : Verify that folder {@code sub2-moved\sub3-with-file\} now exists under {@code
      //     testExecute01\subA\subBToReceiveMoved\} and contains file "PointedToAndToMove.txt" :
      
      sub3WithFile = Path.of(subBToReceiveMoved.toString(), sub2moved.getFileName().toString()
                                                            , sub3WithFile.getFileName().toString());
                                                            
      Assert.assertTrue(sub3WithFile.toFile().exists()
                        , amp(u) + "Step 7a : The folder " + dq(sub3WithFile.toString()) + NL
                                 + "does not exist. That is wrong, the original "
                                 + dq(sub2ToMove.toAbsolutePath().toString()) + " should have become it.");
                                 
      pointedToAndToMove = Path.of(sub3WithFile.toString(), pointedToAndToMove.getFileName().toString());
      
      Assert.assertTrue(pointedToAndToMove.toFile().exists()
                        , amp(u) + "Step 7b : The file " + dq(pointedToAndToMove.toString()) + NL
                                 + "does not exist. That is wrong, it should have been moved to that folder when the original "
                                 + dq(sub2ToMove.toAbsolutePath().toString()) + " became " + dq(sub2moved.toString()) + ".");
                                 
      // 8 : Verify that the 4 shortcuts that were originally pointing to moved / renamed files / folders now point to the
      //     new locations :
      
      //   8.1 : Verify that now the target of shortcut file "testExecute01\PointedToAndToMove.txt.lnk" has become the
      //         absoulte path of "testExecute01\subA\subBToReceiveMoved\sub2-moved\sub3-with-file\PointedToAndToMove.txt" :
      
      final String sub3WithFile_Moved = Path.of(subBToReceiveMoved.toString(), "sub2-moved", "sub3-with-file").toString();
      
      assertShortcutToPathExists(shortcutToFileToMove
                , Path.of(sub3WithFile_Moved, "PointedToAndToMove.txt")
             , sub3WithFile_Moved
      , amp(u) + "Step 8.1a"
      ,amp(u) + "Step 8.1b");
      
      //   8.2 : Verify that now the target and working dir. of shortcut file "testExecute01\sub4.lnk" have become the
      //         absoulte path of "testExecute01\subA\subBToReceiveMoved\sub2-moved\sub3-with-file\sub4\" :
      
      final String sub4_Moved = Path.of(sub3WithFile_Moved, "sub4").toString();
      
      assertShortcutToPathExists(shortcutTo_sub4
                , Path.of(sub4_Moved), sub4_Moved
      , amp(u) + "Step 8.2a"
      ,amp(u) + "Step 8.2b");
      
      //   8.3 : Verify that now the target of shortcut file "testExecute01\sub3-with-file.lnk" has become the absoulte
      //         path of "testExecute01\subA\subBToReceiveMoved\sub2-moved\sub3-with-file\" :
      
      assertShortcutToPathExists(shortcutTo_sub3WithFile
                 ,Path.of(sub3WithFile_Moved), EMPTY
      , amp(u) + "Step 8.3a"
      ,amp(u) + "Step 8.3b");
      
      //   8.4 : Verify that now the target of shortcut file "testExecute01\sub2-to-move.lnk" has become the absoulte path
      //         of "testExecute01\subA\subBToReceiveMoved\sub2-moved\" :
      
      final Path sub2_Moved = Path.of(subBToReceiveMoved.toString(), "sub2-moved");
      
      assertShortcutToPathExists(shortcutTo_sub2ToMove
                , sub2_Moved, EMPTY
      , amp(u) + "Step 8.4a"
      ,amp(u) + "Step 8.4b");
      
      // 9 : Verify that the target of shortcut file "testExecute01\PointedToAndToStay.txt.lnk" is still the absoulte
      //     path of "testExecute01\sub1\sub2a-to-stay\PointedToAndToStay.txt" and has still the same working dir. :
      
      assertShortcutToPathExists(shortcutToFileToStay
                , pointedToAndToStayFile, pointedToAndToStayWorkingDir
      , amp(u) + "Step 9a"
      ,amp(u) + "Step 9b");
      
      // 10 : Cleanup :
      
      final List<File> deleted = FileUtilities.deleteAllFolders(testExecute01.toFile());
      
      Assert.assertEquals(I(deleted.size()), TWO_I
                       , amp(u) + "Step 10 : Error during test cleanup : the two folders that must have been created and now deleted are :"
                                  + NLT + dq(sub1.toString()) + NL + "and"
                                  + NLT + dq(subA.toString()) + "."
                                  + NL  + "Instead, the following " + deleted.size() + " folders were deleted :"
                                  + NLT + listToString(deleted, EMPTY, TAB, EMPTY, NLT2));
                                  
      assertContains(deleted, sub1.toFile(), amp(u) + "Step 10a : " + dq(sub1.toString()) + " was not among the " + deleted.size() + " folders deleted during test cleanup.");
      
      assertContains(deleted, subA.toFile(), amp(u) + "Step 10b : " + dq(subA.toString()) + " was not among the " + deleted.size() + " folders deleted during test cleanup.");
      
      // The tmpTestExecute01 folder must be deleted only if the test succeeds, to allow for its inspection if the test
      // fails. So this deletion is done by the test method itself if it completes, instead of by an after* medhod of
      // the test cycle :
      
      deleteTmpTestExecute01Path();
    }
  }
  
  /**
   * Creates a shortcut on the filesystem.
   *
   * @param shortcutFile    The filepath for the shortcut to create. Must not exist.<br>
   *
   * @param target          The target to set into the created shortcut.<br>
   *
   * @param workFolder      The work folder ("Start in") to set into the created shortcut. May be {@code null}.<br>
   *
   * @param stepDescr       A description of the current step in the test's sequence, to be included in a failure
   *                        message. May be {@code null}.
   *
   * @return {@code null} if the creation of the shortcut succeeds, otherwise failure info.
   */
  private String createShortcut(@NotNull Path shortcutFile, @NotNull Path target, String workFolder, String stepDescr) {
  
    Assert.assertFalse(shortcutFile.toFile().exists(), stepDescr + " : " + shortcutFile + " already exists.");
    
    String fail = null;
    
    try {
    
      final ShellLinkHelper shortcut = ShellLinkHelper.createLink(getCanonicalPath(target.toFile())
                                                              , shortcutFile.toString());
      if (workFolder != null) {
      
        shortcut.getLink().setWorkingDir(workFolder);
        
        shortcut.saveTo(shortcutFile.toString());
      }
    }
    catch (IOException | ShellLinkException e) {
    
      e.printStackTrace();
      
      fail = stepDescr + " : " + e.getMessage() + NL2 + getFullDescriptionWithRootCause(e) + NL2;
      
      this.devLog.log(NL2 + fail);
    }
    return fail;
  }
  
  /**
   * Assert that the given {@code shortcut} exists on the filesystem and has the given {@code expectedTarget} and {@code
   * expectedWorkingDir}.
   *
   * @param shortcut                   The shortcut {@link File#isFile() file} to assert on.<br>
   *
   * @param expectedTarget             The {@link IShortcutUpdater#readTarget target} that the given {@code
   *                                   shortcut} must have for the assertion to not fail. Its {@link Path#toAbsolutePath()
   *                                   absolute form} will be used.<br>
   *
   * @param expectedWorkFolder         String representing the {@link IShortcutUpdater#readWorkingFolder} working folder}
   *                                   that the given {@code shortcut} must have for the assertion not to fail. May be {@link StringUtils#EMPTY
   *                                   empty}.<br>
   *
   * @param prefixMsgShortcutNotFound  The prefix for the message to show if the assertion that the given {@code
   *                                   shortcut} exists fails. May be {@code null} or {@link StringUtils#isEmpty empty}.<br>
   *
   * @param prefixMsgTargetNotMatching The prefix for the message to show if the assertion that the given {@code
   *                                   shortcut} has the {@code expectedTarget}  May be {@code null} or {@link StringUtils#isEmpty
   *                                   empty}.
   */
  private void assertShortcutToPathExists(@NotNull Path   shortcut
                                        , @NotNull Path   expectedTarget
                                        , @NotNull String expectedWorkFolder
                                                 , String prefixMsgShortcutNotFound
                                                 , String prefixMsgTargetNotMatching) {
                                                 
    String sTmp = checkIsExistingFile(shortcut.toFile());
    
    Assert.assertNull(sTmp, prefixMsgShortcutNotFound + " : A shortcut file named "
                                             + dq(shortcut.getFileName().toString()) + NL + "must exist in folder "
                                             + dq(shortcut.getParent().toAbsolutePath().toString())
                                             + NL + "(" + sTmp + ").");
                                             
    final TwoObjects<@NotNull String, @NotNull String> actualFields = this.targetReader.apply(shortcut.toFile());
    
    final String target = actualFields.o1, workFolder = actualFields.o2;
    
    Assert.assertEquals(calcRelativePath(target)
                    , calcRelativePath(expectedTarget.toAbsolutePath().toString())
                     , prefixMsgTargetNotMatching + " : The shortcut file " + dq(shortcut.toAbsolutePath().toString()) + NL + "does not have the expected target.");
                     
    Assert.assertEquals(calcRelativePath(workFolder)
                    , calcRelativePath(expectedWorkFolder)
                     , prefixMsgTargetNotMatching + " : The shortcut file " + dq(shortcut.toAbsolutePath().toString()) + NL + "does not have the expected work folder.");
  }
  
  /**
   * @param path
   *
   * @return The final part of the given {@code path}, starting from the first occurrence of the {@link File#getName()
   *         name} of the {@link FileUtilities#getCurrentFolderAsFile() current folder}.<br>If the given {@code path} is
   *         {@link StringUtils#EMPTY empty}, returns that.
   */
  private static @NotNull String calcRelativePath(@NotNull String path) {
  
    final String result;
    
    if (! path.isEmpty()) {
    
      assertNonBlankNorTrimmable(path);
      
      final String rootFolderName = getCurrentFolderAsFile().getName();
      
      result = path.substring(assertNonNegative(path.indexOf(surround(rootFolderName
                                                                                      , File.separator)), "The path", NLT, dq(path), NL, "must contain", NLT, dq(rootFolderName), NL, "instead it is :", NLT, dq(path), NL, ".")); //NODIR-1305
    }
    else {
    
      result = EMPTY;
    }
    return result;
  }
  
  /**
   * @return The path of folder {@code src\test\resources\testExecute01\}, which is used by some tests and must exist (and
   *         have no <u>subfolders</u> in it) when such tests start. It is not used directly, a {@link #getTmpTestExecute01Path()
   *         copy of it} {@link #createTmpTestExecute01Path() is made} and the tests work on the copy, which is then {@link #deleteTmpTestExecute01Path()
   *         deleted} after the test.
   */
  private static Path getTestExecute01Path() {
  
    return Path.of("src", "test", "resources", "testExecute01").toAbsolutePath();
  }
  
  /**
   * @return The path of folder {@code tmpTestExecute01\}, which is used by some tests. It is in {@link #getTestExecute01Path()
   * the same folder} as the {@code src\test\resources\testExecute01\} folder.
   */
  private static Path getTmpTestExecute01Path() {
  
    return Path.of(getTestExecute01Path().getParent().toString(), "tmpTestExecute01");
  }
  
  /**
   * Creates the {@link #getTmpTestExecute01Path() tmpTestExecute01} folder by making a copy of {@link #getTestExecute01Path()
   * the original} in the same folder. If the folder to create already exists, deletes it first.
   *
   * @return The path of the created folder.
   */
  private static Path createTmpTestExecute01Path() throws IOException {
  
    final Path destPath = deleteTmpTestExecute01Path();
    
    Assert.assertTrue(destPath.toFile().mkdirs(), "Failed to create folder " + dq(getCanonicalPath(destPath.toFile())) + ".");
    
    return destPath;
  }
  
  /**
   * Deletes the {@link #getTmpTestExecute01Path() tmpTestExecute01} folder if it exists.
   *
   * @return The deleted folder.
   */
  private static Path deleteTmpTestExecute01Path() throws IOException {
  
    final Path folder = getTmpTestExecute01Path();
    
    try {
    
      FileUtils.deleteDirectory(folder.toFile());
    }
    catch (IOException e) {
    
      folder.toFile().deleteOnExit();
      
      throw e;
    }
    return folder;
  }
  
  @Test
  void commandLineAllowsNonExistingFromInAlreadyDoneMode() throws Throwable {
  
    final Path base = newTempSubfolder(true);
    
    final Path oldParent = Files.createDirectory(base.resolve("old"));
    
    final File oldFile = oldParent.resolve("Old file.txt").toFile();
    
    final Path newParent = Files.createDirectory(base.resolve("new"));
    
    final File newFile = Files.createFile(newParent.resolve("New file.txt")).toFile();
    
    final File searchFolder = Files.createDirectory(base.resolve("search")).toFile();
    
    final File shortcut = new File(searchFolder, "Old file.txt" + WIN_SHORTCUT_EXTENSION);
    
    ShellLink.createLink(getCanonicalPath(oldFile)).saveTo(getCanonicalPath(shortcut));
    
    final ParsedArgs args = newMixedArgsSpec()
            .parsePartial(new String[] {DASH_STR + MoveWithShortcutsMain.FROM_OPTION_NAME, oldFile.getPath()
                                      , DASH_STR + MoveWithShortcutsMain.TO_OPTION_NAME, newFile.getPath()
                                      , DASH_STR + MoveWithShortcutsMain.SEARCH_OPTION_NAME, searchFolder.getPath()
                                      , DASH_STR + MoveWithShortcutsMain.SHORTCUT_FILE_NAME_OPTION_NAME, "exact"});
                                      
    final List<String> prompts = runMixedAndCaptureInputPrompts(args, ShortcutFileNamePolicy.EXACT
            , EMPTY, EMPTY);
            
    final File renamedShortcut = new File(searchFolder, "New file.txt" + WIN_SHORTCUT_EXTENSION);
    
    Assert.assertEquals(countContaining(prompts, "Enter the path of the file or folder to rename / move"), 0);
    Assert.assertFalse(oldFile.exists(), "The old path should not have been recreated.");
    Assert.assertTrue(newFile.exists(),   "The new path should have been left untouched.");
    Assert.assertTrue(renamedShortcut.exists(), "The shortcut should have been renamed.");
    Assert.assertEquals(new ShellLink(renamedShortcut).resolveTarget(), getCanonicalPath(newFile));
  }
  
  /**
   * Tests that a usable configured default search folder is used without asking for the folder to scan.
   *
   * @throws Throwable If anything fails.
   */
  @Test
  void usableDefaultSearchFolderIsUsedWithoutAsking() throws Throwable {
  
    final Path base = newTempSubfolder(true);
    
    final Path oldParent = Files.createDirectory(base.resolve("old"));
    
    final File oldFile = oldParent.resolve("Old file.txt").toFile();
    
    final Path newParent = Files.createDirectory(base.resolve("new"));
    
    final File newFile = Files.createFile(newParent.resolve("New file.txt")).toFile();
    
    final File searchFolder = Files.createDirectory(base.resolve("search")).toFile();
    
    final File shortcut = new File(searchFolder, "Old file.txt" + WIN_SHORTCUT_EXTENSION);
    
    ShellLink.createLink(getCanonicalPath(oldFile)).saveTo(getCanonicalPath(shortcut));
    
    final ParsedArgs args = newMixedArgsSpec()
            .parsePartial(new String[] {DASH_STR + MoveWithShortcutsMain.FROM_OPTION_NAME, oldFile.getPath()
                                      , DASH_STR + MoveWithShortcutsMain.TO_OPTION_NAME, newFile.getPath()
                                      , DASH_STR + MoveWithShortcutsMain.SHORTCUT_FILE_NAME_OPTION_NAME, "exact"});
                                      
    final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
    
    app.setDefaultSearchPath(new SearchPathDefaults.Resolution(searchFolder.getPath(), null, true));
    
    final List<String> prompts = runMixedAndCaptureInputPrompts(app, args, ShortcutFileNamePolicy.EXACT
            , EMPTY, EMPTY);
            
    Assert.assertEquals(countContaining(prompts, "folder to scan"), 0);
    
    final File renamedShortcut = new File(searchFolder, "New file.txt" + WIN_SHORTCUT_EXTENSION);
    
    Assert.assertTrue(renamedShortcut.exists(), "The shortcut in the default search folder should have been renamed.");
    
    Assert.assertEquals(new ShellLink(renamedShortcut).resolveTarget(), getCanonicalPath(newFile));
  }
  
  @Test
  void mixedRunPromptsOnlyMissingRequiredOptions() throws Throwable {
  
    final File sourceFile = Files.createTempFile(newTempSubfolder(true), "mixedSource_"
                                                , EXTENSION_SEPARATOR + "txt").toFile();
                                                
    final File destinationFile = new File(sourceFile.getParentFile(), "mixedDestination" + EXTENSION_SEPARATOR + "txt");
    
    final File searchFolder = Files.createTempDirectory(this.tempDir, "mixedSearch_").toFile();
    
    final ParsedArgs args = newMixedArgsSpec()
            .parsePartial(new String[] {DASH_STR + MoveWithShortcutsMain.SHORTCUT_FILE_NAME_OPTION_NAME
                                      , "exact"});
                                      
    final List<String> prompts = runMixedAndCaptureInputPrompts(args, ShortcutFileNamePolicy.EXACT
            , sourceFile.getPath(), destinationFile.getPath(), searchFolder.getPath(), EMPTY, EMPTY);
            
    Assert.assertEquals(countContaining(prompts, "Enter the path of the file or folder to rename / move"), 1);
    Assert.assertEquals(countContaining(prompts, "Enter the new name of the file or folder"), 1);
    Assert.assertEquals(countContaining(prompts, "Enter the path of the folder to scan"), 1);
    Assert.assertEquals(countContaining(prompts, "Enter the verbosity level"), 0);
    Assert.assertTrue(destinationFile.exists(), "The file should have been renamed.");
  }
  
  @Test
  void mixedRunPromptsOnlyTheOptionsMissingAfterFrom() throws Throwable {
  
    final File sourceFile = Files.createTempFile(newTempSubfolder(true), "mixedFromSource_"
                                                , EXTENSION_SEPARATOR + "txt").toFile();
                                                
    final File destinationFile = new File(sourceFile.getParentFile(), "mixedFromDestination" + EXTENSION_SEPARATOR
                                                                         + "txt");
                                                                         
    final File searchFolder = Files.createTempDirectory(this.tempDir, "mixedFromSearch_").toFile();
    
    final ParsedArgs args = newMixedArgsSpec()
            .parsePartial(new String[] {DASH_STR + MoveWithShortcutsMain.FROM_OPTION_NAME, sourceFile.getPath()});
            
    final List<String> prompts = runMixedAndCaptureInputPrompts(args, ShortcutFileNamePolicy.NEVER
            , destinationFile.getPath(), searchFolder.getPath(), EMPTY, EMPTY);
            
    Assert.assertEquals(countContaining(prompts, "Enter the path of the file or folder to rename / move"), 0);
    Assert.assertEquals(countContaining(prompts, "Enter the new name of the file or folder"), 1);
    Assert.assertEquals(countContaining(prompts, "Enter the path of the folder to scan"), 1);
  }
  
  @Test
  void mixedRunPromptsNothingWhenAllRequiredOptionsAreGiven() throws Throwable {
  
    final File sourceFile = Files.createTempFile(newTempSubfolder(true), "mixedAllSource_"
                                                , EXTENSION_SEPARATOR + "txt").toFile();
                                                
    final File destinationFile = new File(sourceFile.getParentFile(), "mixedAllDestination" + EXTENSION_SEPARATOR
                                                                         + "txt");
                                                                         
    final File searchFolder = Files.createTempDirectory(this.tempDir, "mixedAllSearch_").toFile();
    
    final ParsedArgs args = newMixedArgsSpec()
            .parsePartial(new String[] {DASH_STR + MoveWithShortcutsMain.FROM_OPTION_NAME, sourceFile.getPath()
                                      , DASH_STR + MoveWithShortcutsMain.TO_OPTION_NAME, destinationFile.getPath()
                                      , DASH_STR + MoveWithShortcutsMain.SEARCH_OPTION_NAME, searchFolder.getPath()});
                                      
    final List<String> prompts = runMixedAndCaptureInputPrompts(args, ShortcutFileNamePolicy.NEVER
            , EMPTY, EMPTY);
            
    Assert.assertEquals(countContaining(prompts, "Enter the path of the file or folder to rename / move"), 0);
    Assert.assertEquals(countContaining(prompts, "Enter the new name of the file or folder"), 0);
    Assert.assertEquals(countContaining(prompts, "Enter the path of the folder to scan"), 0);
  }
  
  @Test
  void mixedRunRepeatsInvalidPromptedValues() throws Throwable {
  
    final File sourceFile = Files.createTempFile(newTempSubfolder(true), "mixedRepeatSource_"
                                                , EXTENSION_SEPARATOR + "txt").toFile();
                                                
    final File destinationFile = new File(sourceFile.getParentFile(), "mixedRepeatDestination" + EXTENSION_SEPARATOR
                                                                         + "txt");
                                                                         
    final File searchFolder = Files.createTempDirectory(this.tempDir, "mixedRepeatSearch_").toFile();
    
    final ParsedArgs args = newMixedArgsSpec()
            .parsePartial(new String[] {DASH_STR + MoveWithShortcutsMain.SHORTCUT_FILE_NAME_OPTION_NAME
                                      , "exact"});
                                      
    final ArgumentCaptor<String> warnings = ArgumentCaptor.forClass(String.class);
    
    final List<String> prompts = runMixedAndCaptureInputPrompts(args, ShortcutFileNamePolicy.EXACT
            , sourceFile.getPath()
            , sourceFile.getPath()
            , destinationFile.getPath()
            , searchFolder.getPath()
            , EMPTY
            , EMPTY);
            
    Assert.assertEquals(countContaining(prompts, "Enter the new name of the file or folder"), 2);
    
    verify(this.mockUserIO, atLeastOnce()).warnChars(warnings.capture());
    Assert.assertTrue(warnings.getAllValues().stream().anyMatch(w -> w.contains("same as the original"))
                    , warnings.getAllValues().toString());
    Assert.assertTrue(destinationFile.exists(), "The file should have been renamed after the retry.");
  }
  
  @Test
  void confirmationMentionsShortcutFileRenamingWhenLeafNameChanges() throws Throwable {
  
    final File sourceFile = Files.createTempFile(newTempSubfolder(true), "promptRename_"
                                                , EXTENSION_SEPARATOR + "txt").toFile();
                                                
    final File destinationFile = new File(sourceFile.getParentFile(), "promptRenamed" + EXTENSION_SEPARATOR + "txt");
    
    final File searchFolder = Files.createTempDirectory(this.tempDir, "promptSearchRename_").toFile();
    
    final String prompt = runWithArgsAndCaptureConfirmationPrompt(sourceFile, destinationFile, searchFolder
                                                                , ShortcutFileNamePolicy.EXACT);
                                                                
    Assert.assertTrue(prompt.contains("and renaming the shortcut files whose own names match the old name"), prompt);
    
    verify(this.mockUserIO, never()).warnChars(contains("has no effect"));
  }
  
  @Test
  void confirmationWarnsWhenPolicyHasNoEffectOnPureFileMove() throws Throwable {
  
    final File sourceFile = Files.createTempFile(newTempSubfolder(true), "promptMoved_"
                                                , EXTENSION_SEPARATOR + "txt").toFile();
                                                
    final File destinationFile = new File(newTempSubfolder(true).toFile(), sourceFile.getName());
    
    final File searchFolder = Files.createTempDirectory(this.tempDir, "promptSearchMove_").toFile();
    
    final String prompt = runWithArgsAndCaptureConfirmationPrompt(sourceFile, destinationFile, searchFolder
                                                                , ShortcutFileNamePolicy.EXACT);
                                                                
    Assert.assertFalse(prompt.contains("and renaming the shortcut files whose own names match the old name"), prompt);
    
    assertNoEffectWarning();
  }
  
  @Test
  void confirmationOmitsShortcutFileRenamingForNeverPolicy() throws Throwable {
  
    final File sourceFile = Files.createTempFile(newTempSubfolder(true), "promptNever_"
                                                , EXTENSION_SEPARATOR + "txt").toFile();
                                                
    final File destinationFile = new File(sourceFile.getParentFile(), "promptNeverRenamed" + EXTENSION_SEPARATOR
                                                                        + "txt");
                                                                        
    final File searchFolder = Files.createTempDirectory(this.tempDir, "promptSearchNever_").toFile();
    
    final String prompt = runWithArgsAndCaptureConfirmationPrompt(sourceFile, destinationFile, searchFolder
                                                                , ShortcutFileNamePolicy.NEVER);
                                                                
    Assert.assertFalse(prompt.contains("and renaming the shortcut files whose own names match the old name"), prompt);
    
    verify(this.mockUserIO, never()).warnChars(contains("has no effect"));
  }
  
  @Test
  void confirmationMentionsShortcutFileRenamingForFolderRename() throws Throwable {
  
    final File sourceFolder = Files.createTempDirectory(newTempSubfolder(true), "promptOldFolder_").toFile();
    
    final File destinationFolder = new File(sourceFolder.getParentFile(), "promptNewFolder_");
    
    final File searchFolder = Files.createTempDirectory(this.tempDir, "promptSearchFolderRename_").toFile();
    
    final String prompt = runWithArgsAndCaptureConfirmationPrompt(sourceFolder, destinationFolder, searchFolder
                                                                , ShortcutFileNamePolicy.DESCENDANT);
                                                                
    Assert.assertTrue(prompt.contains("and renaming the shortcut files whose own names match the old name"), prompt);
    
    verify(this.mockUserIO, never()).warnChars(contains("has no effect"));
  }
  
  @Test
  void confirmationWarnsWhenPolicyHasNoEffectOnPureFolderMove() throws Throwable {
  
    final File sourceFolder = Files.createTempDirectory(newTempSubfolder(true), "promptMovedFolder_").toFile();
    
    final File destinationFolder = new File(newTempSubfolder(true).toFile(), sourceFolder.getName());
    
    final File searchFolder = Files.createTempDirectory(this.tempDir, "promptSearchFolderMove_").toFile();
    
    final String prompt = runWithArgsAndCaptureConfirmationPrompt(sourceFolder, destinationFolder, searchFolder
                                                                , ShortcutFileNamePolicy.DESCENDANT);
                                                                
    Assert.assertFalse(prompt.contains("and renaming the shortcut files whose own names match the old name"), prompt);
    
    assertNoEffectWarning();
  }
  
  @Test
  void shortcutsUpdaterKindIdsAndDescriptions() {
  
    Assert.assertTrue(asList(ShortcutsUpdaterKind.ids()).contains("ps-scripts-multi"));
    
    Assert.assertEquals(ShortcutsUpdaterKind.parse("PS-SCRIPTS-MULTI"), ShortcutsUpdaterKind.PS_SCRIPTS_MULTI);
    
    Assert.assertTrue(asList(ShortcutsUpdaterKind.ids()).contains("mslinks-one-by-one"));
    
    Assert.assertEquals(ShortcutsUpdaterKind.parse("MSLINKS-ONE-BY-ONE"), ShortcutsUpdaterKind.MSLINKS_ONE_BY_ONE);
    
    Assert.assertEquals(ShortcutsUpdaterKind.defaultKind(), ShortcutsUpdaterKind.PS_SCRIPTS_MULTI);
    
    Assert.assertFalse(ShortcutsUpdaterKind.PS_SCRIPTS_MULTI.getDescription().isBlank());
    
    for (final ShortcutsUpdaterKind kind : ShortcutsUpdaterKind.values()) {
    
      Assert.assertFalse(kind.getDescription().isBlank());
    }
    
    Assert.expectThrows(IllegalArgumentException.class, () -> ShortcutsUpdaterKind.parse("bogus"));
  }
  
  @Test
  void configParamsLoadSelectedUpdater() {
  
    final MoveWithShortcutsParams params = new MoveWithShortcutsParams(
            Map.of("ShortcutsUpdater", "ps-scripts-multi"), "test configuration", this.devLog);
            
    params.populate();
    params.validate();
    
    Assert.assertEquals(params.getShortcutsUpdaterId(), "ps-scripts-multi");
    
    final MoveWithShortcutsParams defaults = new MoveWithShortcutsParams(
            Map.of("Other", "value"), "test configuration", this.devLog);
            
    defaults.populate();
    defaults.validate();
    
    Assert.assertEquals(defaults.getShortcutsUpdaterId(), ShortcutsUpdaterKind.defaultKind().getId());
  }
  
  @Test
  void configFileAndCliSelectionWork() throws Throwable {
  
    final MoveWithShortcutsParams params = ShortcutsUpdaterConfig.readConfiguredParams(this.mockAppContext);
    
    Assert.assertEquals(params.getShortcutsUpdaterId(), "ps-scripts-multi");
    
    final ParsedArgs args = newMixedArgsSpec()
            .parsePartial(new String[] {DASH_STR + MoveWithShortcutsMain.SHORTCUTS_UPDATER_OPTION_NAME
                                      , "ps-scripts-multi"});
                                      
    Assert.assertEquals(MoveWithShortcutsMain.selectShortcutsUpdater(args, this.mockAppContext, params)
                      , ShortcutsUpdaterKind.PS_SCRIPTS_MULTI);
                      
    Assert.assertEquals(MoveWithShortcutsMain.selectShortcutsUpdater(null, this.mockAppContext, params)
                      , ShortcutsUpdaterKind.PS_SCRIPTS_MULTI);
  }
  
  /**
   * Returns an MWS-like command-line specification for the mixed-mode tests.
   *
   * @return The specification.
   */
  private static DCommandLineSpec newMixedArgsSpec() {
  
    return DCommandLineSpec.newSpec(APP_NAME, APP_DESCR)
                           .addOption(OptionSpec.option(MoveWithShortcutsMain.FROM_OPTION_NAME, "from")
                                                .required().fileOrFolderPath())
                           .addOption(OptionSpec.option(MoveWithShortcutsMain.TO_OPTION_NAME, "to").required())
                           .addOption(OptionSpec.option(MoveWithShortcutsMain.SEARCH_OPTION_NAME, "search")
                                                .required().existingFolder())
                           .addOption(OptionSpec.option(MoveWithShortcutsMain.DEFAULT_SEARCH_OPTION_NAME, "default")
                                                .fileOrFolderPath())
                           .addOption(OptionSpec.option(MoveWithShortcutsMain.SHORTCUTS_UPDATER_OPTION_NAME, "updater")
                                                .allowedValues("ps-scripts-multi"))
                           .addOption(OptionSpec.option(MoveWithShortcutsMain.VERBOSITY_OPTION_NAME
                                                      , "verbosity")
                                                .intRange(ZERO_i, MAX_VERBOSITY)
                                                .defaultValue(S(MAX_VERBOSITY)))
                           .addOption(OptionSpec.option(MoveWithShortcutsMain.SHORTCUT_FILE_NAME_OPTION_NAME
                                                      , "policy")
                                                .allowedValues("never", "exact", "descendant")
                                                .defaultValue("exact"));
  }
  
  /**
   * Runs the mixed-mode path with the given answers, and returns all the input prompts.
   *
   * @param args The partially parsed arguments.<br>
   *
   * @param shortcutFileNamePolicy The shortcut-file name policy.<br>
   *
   * @param answers The answers to give to the input prompts.
   *
   * @return The prompts shown to the user.
   */
  private List<String> runMixedAndCaptureInputPrompts(ParsedArgs args
                                                    , ShortcutFileNamePolicy shortcutFileNamePolicy
                                                    , String... answers) throws Throwable {
                                                    
    return runMixedAndCaptureInputPrompts(MoveWithShortcuts.newInstance(this.mockAppContext), args
                                        , shortcutFileNamePolicy, answers);
  }
  
  /**
   * Runs the mixed-mode path with the given app instance and answers, and returns all the input prompts.
   *
   * @param app The app instance, already configured.<br>
   *
   * @param args The partially parsed arguments.<br>
   *
   * @param shortcutFileNamePolicy The shortcut-file name policy.<br>
   *
   * @param answers The answers to give to the input prompts.
   *
   * @return The prompts asked.
   *
   * @throws Throwable If anything fails.
   */
  private List<String> runMixedAndCaptureInputPrompts(MoveWithShortcuts app, ParsedArgs args
                                                    , ShortcutFileNamePolicy shortcutFileNamePolicy
                                                    , String... answers) throws Throwable {
                                                    
    clearInvocations(this.mockUserIO);
    
    lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString()))
             .thenReturn(answers[ZERO_i], Arrays.copyOfRange(answers, ONE_i, answers.length));
             
    app.run(this.updatersToTest.get(ZERO_i), args, shortcutFileNamePolicy, false);
    
    final ArgumentCaptor<String> prompts = ArgumentCaptor.forClass(String.class);
    
    verify(this.mockUserIO, atLeastOnce()).in(prompts.capture(), anyString(), anyString());
    
    return prompts.getAllValues();
  }
  
  /**
   * Counts the prompts containing the given fragment.
   *
   * @param prompts The prompts.<br>
   *
   * @param fragment The fragment to look for.
   *
   * @return The number of matching prompts.
   */
  private static int countContaining(List<String> prompts, String fragment) {
  
    return Math.toIntExact(prompts.stream().filter(prompt -> prompt.contains(fragment)).count());
  }
  
  /**
   * Runs the app with the given command-line values and returns the start-confirmation prompt.
   *
   * @param original The file or folder to rename / move.<br>
   *
   * @param destination The destination file or folder.<br>
   *
   * @param searchFolder The folder under which to search for shortcuts.<br>
   *
   * @param shortcutFileNamePolicy The shortcut-file name policy.
   *
   * @return The start-confirmation prompt.
   */
  private String runWithArgsAndCaptureConfirmationPrompt(@NotNull File original
                                                       , @NotNull File destination
                                                       , @NotNull File searchFolder
                                                       , @NotNull ShortcutFileNamePolicy shortcutFileNamePolicy) throws Throwable {
                                                       
    clearInvocations(this.mockUserIO);
    
    lenient().when(this.mockUserIO.in(anyString(), anyString(), anyString())).thenReturn(EMPTY);
    
    final MoveWithShortcuts app = MoveWithShortcuts.newInstance(this.mockAppContext);
    
    app.run(this.updatersToTest.get(ZERO_i), original.getPath(), destination.getPath(), searchFolder.getPath()
          , shortcutFileNamePolicy, false);
          
    final ArgumentCaptor<String> prompts = ArgumentCaptor.forClass(String.class);
    
    verify(this.mockUserIO, atLeastOnce()).in(prompts.capture(), anyString(), anyString());
    
    return prompts.getAllValues().stream()
                  .filter(prompt -> prompt.contains("Press Enter to confirm"))
                  .findFirst()
                  .orElseThrow();
  }
  
  /**
   * Asserts that the no-effect warning for the shortcut-file name policy has been shown.
   */
  private void assertNoEffectWarning() {
  
    final ArgumentCaptor<String> warnings = ArgumentCaptor.forClass(String.class);
    
    verify(this.mockUserIO, atLeastOnce()).warnChars(warnings.capture());
    
    Assert.assertTrue(warnings.getAllValues().stream().anyMatch(w -> w.contains("has no effect"))
                    , warnings.getAllValues().toString());
  }
  
  /**
   * @param create Whether the returned temp path must be created if it does not exist.
   *
   * @return The path of a subfolder of {@link #tempDir} that did not exist when the method was called. Its name is the
   *         next value of {@link #nextTempDirCounter}.
   */
  private @NotNull Path newTempSubfolder(boolean create) throws IOException {
  
    final Path result = Path.of(this.tempDir.toString(), S(++this.nextTempDirCounter));
    
    Assert.assertNotNull(checkIsExistingFolder(result.toString()), "Invalid test prerequisite, the subfolder " + getCanonicalPath(result.toFile()) + " already exists.");
    
    if (create) {
    
      Files.createDirectories(result);
    }
    return result;
  }
  
  /**
   * "amp" = "Assertion Message Prefix", mentions the given {@code currentUpdater}, supposed to be from the {@link
   * #updatersToTest}.
   *
   * @param currentUpdater
   *
   * @return The prefix for the assertion messages.
   */
  private static String amp(@NotNull IShortcutsUpdater currentUpdater) {
  
    String result = "Current Updater : " + currentUpdater.getClass().getSimpleName();
    
    if (currentUpdater instanceof WinShortcutsUpdater_OneByOne updaterOneByOne) {
    
      result += " with " + updaterOneByOne.getShortcutTargetUpdater().getClass().getSimpleName();
    }
    return result + " :" + NLT;
  }
  
  /**
   * Removes from {@link #updatersToTest} the ones that are instances of {@link WinShortcutsUpdater_OneByOne} and {@link WinShortcutsUpdater_OneByOne#shortcutTargetUpdater
   * have} the given {@code unwantedUpdater} as the object to operate on the single shortcut.<br>This is used by the
   * tests that a given implementation cannot pass (2026-12-10): {@link WinShortcutUpdater_DeepSeek_NoLibs01} is
   * deprecated because it does not work in certain situations, and {@link WinShortcutUpdater_mslinks} updates the
   * target only, so it cannot satisfy a test that also checks the work folder ("Start in").
   *
   * @param unwantedClass The class of the {@link IShortcutUpdater} that, if used by the {@link #updatersToTest}
   *                        that are instances of {@link WinShortcutsUpdater_OneByOne}, causes those updaters to be
   *                        removed from {@link #updatersToTest}.
   *
   * @return How many elements of {@link #updatersToTest} have been removed.
   */
  @SuppressWarnings("deprecation")
  private int remove__WinShortcutsUpdater_OneByOne__HavingShortcutUpdater(
                                                         @NotNull Class<? extends IShortcutUpdater> unwantedClass) {
                                                         
    Assert.assertNotNull(unwantedClass, "unwantedClass");
    
    int result = ZERO_i;
    
    for (final ListIterator<? extends IShortcutsUpdater> iterator = this.updatersToTest.listIterator();
                                                                          iterator.hasNext();) {
                                                                          
      final IShortcutsUpdater updater = iterator.next();
      
      if (updater instanceof WinShortcutsUpdater_OneByOne updaterOneByOne) {
      
        if (updaterOneByOne.getShortcutTargetUpdater().getClass().equals(unwantedClass)) {
        
          this.devLog.log("Removing a " + updater.getClass().getSimpleName() + " from the list of the " + this.updatersToTest.size() + " " + IShortcutsUpdater.class.getSimpleName() + " updaters to test.");
          
          iterator.remove();
          
          ++result;
        }
      }
    }
    return result;
  }
  
  /**
   * {@link MoveWithShortcuts#run( IShortcutsUpdater ) Runs} the given {@code app} with the given {@code updater}, and
   * if that throws a {@link RuntimeException}, catches it and rethrows a new one of the same type with the same {@link Throwable#getMessage()
   * message} but prefixed by the {@link #amp( IShortcutsUpdater ) Assertion Message Prefix} for the {@code updater}.
   *
   * @param app The {@link MoveWithShortcuts} instance to run.<br>
   *
   * @param updater The updater to use.
   *
   * @throws UserRequestedTermination If the user cancels.<br>
   *
   * @throws IOException If the operation fails.
   */
  private static void runApp(MoveWithShortcuts app, IShortcutsUpdater updater) throws UserRequestedTermination, IOException {
  
    try {
    
      app.run(updater);
    }
    catch (RuntimeException re) {
    
      throw getExceptionSupplier(re.getClass(), re, amp(updater) + re.getMessage()
                  , m -> app.getAppContext().outUserLog(m)).get();
    }
  }
  
  /**
   * {@link MoveWithShortcuts#execute( File, TwoObjects, File, IShortcutsUpdater) Executes} the given {@code app} with the
   * given {@code updater}, and if that throws a {@link RuntimeException}, catches it and rethrows a new one of the same
   * type with the same {@link Throwable#getMessage() message} but prefixed by the {@link #amp( IShortcutsUpdater )
   * Assertion Message Prefix} for the {@code updater} and with its {@link Throwable#getCause() cause}.
   *
   * @param app                     The {@link MoveWithShortcuts} instance to {@link MoveWithShortcuts#execute(File, TwoObjects, File, IShortcutsUpdater)
   *                                execute}.<br>
   *                                
   * @param originalFileOrFolder    Same param of {@link MoveWithShortcuts#execute(File, TwoObjects, File, IShortcutsUpdater)}.<br>
   *                                
   * @param destinationFileOrFolder Same param of {@link MoveWithShortcuts#execute(File, TwoObjects, File, IShortcutsUpdater)}.<br>
   *                                
   * @param searchFolder            Same param of {@link MoveWithShortcuts#execute(File, TwoObjects, File, IShortcutsUpdater)}.<br>
   *                                
   * @param updater                 Same param of {@link MoveWithShortcuts#execute(File, TwoObjects, File, IShortcutsUpdater)}.<br>
   *
   * @throws UserRequestedTermination If the user cancels.<br>
   *
   * @throws IOException If the operation fails.
   */
  private static void executeApp(@NotNull MoveWithShortcuts app
                               , @NotNull File originalFileOrFolder
                               , @NotNull TwoObjects<@NotNull File, @NotNull Boolean> destinationFileOrFolder
                               , @NotNull File searchFolder
                               , @NotNull IShortcutsUpdater updater) throws UserRequestedTermination, IOException {
                               
    try {
    
      app.execute(originalFileOrFolder, destinationFileOrFolder, searchFolder, updater);
    }
    catch (RuntimeException re) {
    
      throw getExceptionSupplier(re.getClass(), re, amp(updater) + re.getMessage()
                  , m -> app.getAppContext().outUserLog(m)).get();
    }
  }
  
}
