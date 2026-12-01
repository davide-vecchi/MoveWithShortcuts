/**
 * Created by Davide on 2026-10-22 .
 */
package move_with_shortcuts;


import dlog.log.Log;
import dparam.AParams;
import dparam.ParamMono;
import dutil.string.value_parser.BooleanStringParser;
import dutil.string.value_parser.IntegerStringParser;
import dutil.string.value_parser.NeutralStringParser;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;

import java.io.Serial;
import java.util.Map;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;


/**
 * The configuration parameters of MWS that can be read from its configuration file.
 */
public final class MoveWithShortcutsParams extends AParams<Object> {


  @Serial
  private static final long serialVersionUID = 1L;
  
  /**
   * The name of the parameter selecting the shortcuts updater implementation.
   */
  static final String SHORTCUTS_UPDATER_PARAM_NAME = "ShortcutsUpdater";
  
  /**
   * The name of the parameter that enables or disables the Windows Explorer context-menu integration.
   */
  static final String CREATE_CONTEXT_MENU_PARAM_NAME = "CreateContextMenu";
  
  /**
   * The name of the parameter that selects console mode instead of the default GUI mode.
   */
  static final String CONSOLE_PARAM_NAME = "Console";
  
  /**
   * The name of the parameter giving the default folder to scan for shortcuts.
   */
  static final String DEFAULT_SEARCH_PATH_PARAM_NAME = "DefaultSearchPath";
  
  /**
   * The name of the parameter that preserves the shortcut files' last-write time.
   */
  static final String PRESERVE_SHORTCUT_TIMESTAMPS_PARAM_NAME = "PreserveShortcutTimestamps";
  
  /**
   * The name of the parameter giving the font family of the GUI operation-detail area.
   */
  static final String STATUS_AREA_FONT_FAMILY_PARAM_NAME = "StatusAreaFontFamily";
  
  /**
   * The name of the parameter giving the point size of the GUI operation-detail area's font.
   */
  static final String STATUS_AREA_FONT_SIZE_PARAM_NAME = "StatusAreaFontSize";
  
  /**
   * The name of the parameter selecting the policy for the source folders that a folder move leaves empty.
   */
  static final String SOURCE_FOLDER_CLEANUP_PARAM_NAME = "SourceFolderCleanup";
  
  /**
   * The shortcuts updater implementation ID, or the default if the parameter is missing.
   */
  @Getter
  private final ParamMono<Object, String> shortcutsUpdater;
  
  /**
   * Whether MWS must create or update the Windows Explorer context-menu integration at startup, or the default if the
   * parameter is missing.
   */
  @Getter
  private final ParamMono<Object, Boolean> createContextMenu;
  
  /**
   * Whether MWS must start in console mode instead of the default GUI mode, or the default if the parameter is
   * missing.
   */
  @Getter
  private final ParamMono<Object, Boolean> console;
  
  /**
   * The default folder to scan for shortcuts, or {@code null} if the parameter is missing.
   */
  private final ParamMono<Object, String> defaultSearchPath;
  
  /**
   * Whether MWS must preserve the shortcut files' last-write time, or the default if the parameter is missing.
   */
  @Getter
  private final ParamMono<Object, Boolean> preserveShortcutTimestamps;
  
  /**
   * The font family of the GUI operation-detail area, or {@code null} if the parameter is missing.
   */
  private final ParamMono<Object, String> statusAreaFontFamily;
  
  /**
   * The point size of the GUI operation-detail area's font, or {@code null} if the parameter is missing.
   */
  private final ParamMono<Object, Integer> statusAreaFontSize;
  
  /**
   * The policy for the source folders that a folder move leaves empty, or the default if the parameter is missing.
   */
  private final ParamMono<Object, String> sourceFolderCleanup;
  
  
  /**
   * @param configurationMap {@link #configurationMap}.<br>
   *
   * @param sourceDescr {@link #sourceDescr}.<br>
   *
   * @param log {@link #log}.
   */
  MoveWithShortcutsParams(@NotNull Map<String, String> configurationMap, String sourceDescr, @NotNull Log log) {
  
    super(configurationMap, null, sourceDescr, log);
    
    this.shortcutsUpdater = newParamMono(SHORTCUTS_UPDATER_PARAM_NAME);
    
    this.createContextMenu = newParamMono(CREATE_CONTEXT_MENU_PARAM_NAME);
    
    this.console = newParamMono(CONSOLE_PARAM_NAME);
    
    this.defaultSearchPath = newParamMono(DEFAULT_SEARCH_PATH_PARAM_NAME);
    
    this.preserveShortcutTimestamps = newParamMono(PRESERVE_SHORTCUT_TIMESTAMPS_PARAM_NAME);
    
    this.statusAreaFontFamily = newParamMono(STATUS_AREA_FONT_FAMILY_PARAM_NAME);
    
    this.statusAreaFontSize = newParamMono(STATUS_AREA_FONT_SIZE_PARAM_NAME);
    
    this.sourceFolderCleanup = newParamMono(SOURCE_FOLDER_CLEANUP_PARAM_NAME);
  }
  
  
  /**
   * Populates the configuration parameters from the configuration map.
   */
  @Override
  public void populate() {
  
    this.shortcutsUpdater.setValueParser(new NeutralStringParser())
                        .loadOptionalValue(ShortcutsUpdaterKind.defaultKind().getId());
                        
    this.createContextMenu.setValueParser(new BooleanStringParser())
                          .loadOptionalValue(TRUE);
                          
    this.console.setValueParser(new BooleanStringParser())
                .loadOptionalValue(FALSE);
                
    this.defaultSearchPath.setValueParser(new NeutralStringParser())
                          .loadOptionalValue(null);
                          
    this.preserveShortcutTimestamps.setValueParser(new BooleanStringParser())
                                   .loadOptionalValue(FALSE);
                                   
    this.statusAreaFontFamily.setValueParser(new NeutralStringParser())
                             .loadOptionalValue(null);
                             
    this.statusAreaFontSize.setValueParser(new IntegerStringParser())
                           .loadOptionalValue(null);
                           
    this.sourceFolderCleanup.setValueParser(new NeutralStringParser())
                            .loadOptionalValue(SourceFolderCleanupPolicy.defaultPolicy().getId());
  }
  
  /**
   * Validates the configuration parameters.
   */
  @Override
  public void validate() {
  
    // The selected implementation ID is validated when the updater is chosen.
    
    SourceFolderCleanupPolicy.parse(this.sourceFolderCleanup.value);
  }
  
  /**
   * Returns the selected shortcuts updater implementation ID.
   *
   * @return The ID.
   */
  String getShortcutsUpdaterId() {
  
    return this.shortcutsUpdater.value;
  }
  
  /**
   * Tells whether MWS must create or update the Windows Explorer context-menu integration at startup.
   *
   * @return Whether the integration must be created or updated.
   */
  boolean isCreateContextMenu() {
  
    return this.createContextMenu.value.booleanValue();
  }
  
  /**
   * Tells whether MWS must start in console mode instead of the default GUI mode.
   *
   * @return Whether console mode is selected.
   */
  boolean isConsole() {
  
    return this.console.value.booleanValue();
  }
  
  /**
   * Returns the configured default search folder.
   *
   * @return The configured value, or {@code null} if the parameter is absent.
   */
  String getDefaultSearchPath() {
  
    return this.defaultSearchPath.value;
  }
  
  /**
   * Tells whether MWS must preserve the shortcut files' last-write time.
   *
   * @return Whether the timestamps must be preserved.
   */
  boolean isPreserveShortcutTimestamps() {
  
    return this.preserveShortcutTimestamps.value.booleanValue();
  }
  
  /**
   * Returns the configured font family of the GUI operation-detail area.
   *
   * @return The configured value, or {@code null} if the parameter is absent.
   */
  String getStatusAreaFontFamily() {
  
    return this.statusAreaFontFamily.value;
  }
  
  /**
   * Returns the configured point size of the GUI operation-detail area's font.
   *
   * @return The configured value, or {@code null} if the parameter is absent.
   */
  Integer getStatusAreaFontSize() {
  
    return this.statusAreaFontSize.value;
  }
  
  /**
   * Returns the configured policy for the source folders that a folder move leaves empty.
   *
   * @return The configured policy ID.
   */
  String getSourceFolderCleanupId() {
  
    return this.sourceFolderCleanup.value;
  }
}
