/**
 * Created by Davide on 2026-10-23 .
 */
package move_with_shortcuts;


import jakarta.validation.constraints.NotNull;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.text.DefaultEditorKit;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.io.Serial;
import java.util.List;

import static dfile.file.FileUtilities.getCanonicalPath;
import static org.apache.commons.lang3.StringUtils.EMPTY;


// @formatter:off


/**
 * A text field that accepts files and folders dropped from Windows Explorer, setting the dropped item's full path as
 * its text. It keeps the standard text-field transfer handler, so the clipboard actions and the context menu work as
 * usual.
 */
final class PathTextField extends JTextField {


  @Serial
  private static final long serialVersionUID = 1L;
  
  /**
   * Whether the next focus gain must select all the text.
   */
  private boolean selectAllOnNextFocus = true;
  
  
  /**
   * Factory method.
   *
   * @return The new text field.
   */
  static PathTextField newInstance() {
  
    final PathTextField result = new PathTextField();
    
    result.installDropTarget();
    
    return result;
  }
  
  /**
   * Private constructor.
   */
  private PathTextField() {
  
    super();
    
    installContextMenu();
    
    addFocusListener(new FocusAdapter() {
    
      /**
       * Selects all the text on the first focus gain.
       *
       * @param e The focus event.
       */
      @Override
      public void focusGained(FocusEvent e) {
      
        selectAllTextOnFocusGain();
      }
    });
  }
  
  
  /**
   * Installs the drop target that accepts the paths dragged onto this field.
   */
  private void installDropTarget() {
  
    new DropTarget(this, DnDConstants.ACTION_COPY, new PathDropTargetListener(), true);
  }
  
  
  /**
   * Selects all the text when the next focus gain arrives, while the field still asks for it.
   */
  private void selectAllTextOnFocusGain() {
  
    if (this.selectAllOnNextFocus) {
    
      selectAll();
      
      this.selectAllOnNextFocus = false;
    }
  }
  
  
  /**
   * Installs the standard text context menu, because Swing text fields do not provide one by default.
   */
  private void installContextMenu() {
  
    final JPopupMenu menu = new JPopupMenu();
    
    final ActionMap actions = getActionMap();
    
    final int menuMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    
    addMenuItem(menu, actions.get(DefaultEditorKit.cutAction), KeyStroke.getKeyStroke(KeyEvent.VK_X, menuMask));
    
    addMenuItem(menu, actions.get(DefaultEditorKit.copyAction), KeyStroke.getKeyStroke(KeyEvent.VK_C, menuMask));
    
    addMenuItem(menu, actions.get(DefaultEditorKit.pasteAction), KeyStroke.getKeyStroke(KeyEvent.VK_V, menuMask));
    
    final Action deleteAction = new AbstractAction("Delete") {
    
      @Serial
      private static final long serialVersionUID = -1045349533151480179L;
      
      /**
       * Deletes the selected text.
       *
       * @param e The action event.
       */
      @Override
      public void actionPerformed(ActionEvent e) {
      
        replaceSelection(EMPTY);
      }
    };
    
    addMenuItem(menu, deleteAction, KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0));
    
    menu.addSeparator();
    
    addMenuItem(menu, actions.get(DefaultEditorKit.selectAllAction)
               , KeyStroke.getKeyStroke(KeyEvent.VK_A, menuMask));
               
    setComponentPopupMenu(menu);
  }
  
  /**
   * Adds one action to a popup menu, when the action exists.
   *
   * @param menu The popup menu.<br>
   *
   * @param action The action, or {@code null}.<br>
   *
   * @param accelerator The accelerator to assign, or {@code null}.
   */
  private static void addMenuItem(@NotNull JPopupMenu menu, Action action, KeyStroke accelerator) {
  
    if (action != null) {
    
      final JMenuItem item = new JMenuItem(action);
      
      item.setAccelerator(accelerator);
      
      menu.add(item);
    }
  }
  
  
  /**
   * Drop target listener that accepts a dropped file or folder, rejecting a drop of more than one item.
   */
  private final class PathDropTargetListener extends DropTargetAdapter {
  
  
    /**
     * Accepts or rejects the drag when it enters this field.
     *
     * @param dtde The drag event.
     */
    @Override
    public void dragEnter(@NotNull DropTargetDragEvent dtde) {
    
      acceptOrReject(dtde);
    }
    
    /**
     * Accepts or rejects the drag while it is over this field.
     *
     * @param dtde The drag event.
     */
    @Override
    public void dragOver(@NotNull DropTargetDragEvent dtde) {
    
      acceptOrReject(dtde);
    }
    
    /**
     * Sets this field's text to the full path of the dropped file or folder, rejecting a drop of more than one item.
     *
     * @param dtde The drop event.
     */
    @Override
    @SuppressWarnings({"unchecked", "DataFlowIssue"})
    public void drop(@NotNull DropTargetDropEvent dtde) {
    
      if (! dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
      
        dtde.rejectDrop();
      }
      else {
      
        dtde.acceptDrop(DnDConstants.ACTION_COPY);
        
        boolean success = false;
        
        try {
        
          final Transferable transferable = dtde.getTransferable();
          
          final List<File> files = (List<File>) transferable.getTransferData(DataFlavor.javaFileListFlavor);
          
          if (files.size() == 1) {
          
            final PathTextField target = PathTextField.this;
            
            target.setText(getCanonicalPath(files.getFirst()));
            
            target.selectAll();
            
            target.selectAllOnNextFocus = false;
            
            target.requestFocusInWindow();
            
            success = true;
          }
          else if (files.size() > 1) {
          
            JOptionPane.showMessageDialog(PathTextField.this
                                        , "Please drop only one file or folder at a time."
                                        , "Drop not accepted", JOptionPane.WARNING_MESSAGE);
          }
        }
        catch (UnsupportedFlavorException | IOException e) {
        
          success = false;
        }
        finally {
        
          dtde.dropComplete(success);
        }
      }
    }
    
    /**
     * Accepts the drag as a copy when it carries a file list, and rejects it otherwise.
     *
     * @param dtde The drag event.
     */
    private static void acceptOrReject(@NotNull DropTargetDragEvent dtde) {
    
      if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
      
        dtde.acceptDrag(DnDConstants.ACTION_COPY);
      }
      else {
      
        dtde.rejectDrag();
      }
    }
  }
  
}
