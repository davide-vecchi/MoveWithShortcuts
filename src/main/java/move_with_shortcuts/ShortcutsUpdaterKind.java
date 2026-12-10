/**
 * Created by Davide on 2026-10-22 .
 */
package move_with_shortcuts;


import application.AAppContext;
import dfile.shortcut.IShortcutsUpdater;
import dfile.shortcut.WinShortcutUpdater_mslinks;
import dfile.shortcut.WinShortcutsUpdater_OneByOne;
import dfile.shortcut.WinShortcutsUpdater_PSScriptsMulti;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;

import java.util.Arrays;
import java.util.function.Function;

import static dutil.object.ObjectUtilities.assertNonNull;
import static dutil.string.TextUtilities.assertNonBlank;
import static dutil.string.TextUtilities.dq;


/**
 * The shortcuts updater implementations that MWS can select.
 */
enum ShortcutsUpdaterKind {


  /**
   * The PowerShell-based updater that processes all shortcuts in one process.
   */
  PS_SCRIPTS_MULTI(    "ps-scripts-multi"
    , "PowerShell, one process for all shortcuts (WScript.Shell COM)."
    , ac -> WinShortcutsUpdater_PSScriptsMulti.newInstance(null, ac)),
    
  /**
   * The mslinks-based updater, wrapped in the one-by-one updater that adds the interactive questions and the
   * pause-for-user-input behavior. It updates the target only, not the work folder.
   */
  MSLINKS_ONE_BY_ONE(  "mslinks-one-by-one"
    , "One-by-one updater (WinShortcutsUpdater_OneByOne) to WinShortcutUpdater_mslinks."
    , ac -> WinShortcutsUpdater_OneByOne.newInstance(WinShortcutUpdater_mslinks.newInstance(ac.devLog), MoveWithShortcuts.CANCEL_CHARS, ac));
  
  // The JNA-based implementation will be added by MWS-0028.
  
  /**
   * The identifier used on the command line and in the configuration to select this kind.
   */
  @Getter
  private final String id;
  
  /**
   * The description shown by the GUI combo box and by the command-line selection prompt.
   */
  @Getter
  private final String description;
  
  /**
   * The factory that creates a new updater of this kind.
   */
  private final Function<AAppContext, IShortcutsUpdater> factory;
  
  
  /**
   * @param id          {@link #id}.<br>
   *
   * @param description {@link #description}.<br>
   *
   * @param factory     {@link #factory}.
   */
  ShortcutsUpdaterKind(@NotBlank String                                   id,     @NotBlank String description
                     , @NotNull  Function<AAppContext, IShortcutsUpdater> factory) {
                     
    this.id =          assertNonBlank(id);
    
    this.description = assertNonBlank(description);
    
    this.factory =     assertNonNull(   factory);
  }
  
  
  /**
   * Returns the kind used when no choice is given.
   *
   * @return The default kind.
   */
  static ShortcutsUpdaterKind defaultKind() {
  
    return PS_SCRIPTS_MULTI;
  }
  
  /**
   * Returns the IDs of all the available kinds, in declaration order.
   *
   * @return The IDs.
   */
  static String[] ids() {
  
    return Arrays.stream(values()).map(ShortcutsUpdaterKind::getId).toArray(String[]::new);
  }
  
  /**
   * Returns the kind with the given ID.
   *
   * @param id The ID, matched case-insensitively.
   *
   * @return The kind.
   *
   * @throws IllegalArgumentException If the ID does not name an available kind.
   */
  static ShortcutsUpdaterKind parse(@NotBlank String id) {
  
    final String trimmedId = id.trim();
    
    return Arrays.stream(values())
                 .filter(kind -> kind.id.equalsIgnoreCase(trimmedId))
                 .findFirst()
                 .orElseThrow(() -> new IllegalArgumentException(
                                                     "Unknown shortcuts updater implementation " + dq(id)
                                                   + " ; expected one of " + String.join(", ", ids()) + "."));
  }
  
  /**
   * Creates a new updater of this kind.
   *
   * @param appContext The application context to use.
   *
   * @return The new updater.
   */
  IShortcutsUpdater newUpdater(@NotNull AAppContext appContext) {
  
    return this.factory.apply(appContext);
  }
  
}
