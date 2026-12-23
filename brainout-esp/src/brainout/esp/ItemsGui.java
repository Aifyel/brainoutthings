package brainout.esp;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Callable GUI for the item finder.
 *
 * Flow:
 *   1. list of every pickable consumable item (read from the live game) is
 *      shown in a scrollable list;
 *   2. type into the search field to filter;
 *   3. pick one (double-click or the "Найти" button);
 *   4. the overlay highlights the nearest storage containing that item, with
 *      its distance.
 *
 * The window is non-modal and decorated: it can sit on top of the game, and
 * the player closes it (or lets it stay open) at their own pace.
 */
public class ItemsGui extends JFrame
{
    private final GameBridge bridge;
    private final DefaultListModel<ItemDef> model = new DefaultListModel<>();
    private final JList<ItemDef> list = new JList<>(model);
    private final JTextField search = new JTextField();
    private final JLabel statusLabel = new JLabel("Не выбрано предмет");
    private final JButton findButton = new JButton("Найти");
    private final JButton clearButton = new JButton("Очистить");
    private final JButton reloadButton = new JButton("Обновить список");

    private List<ItemDef> allItems = new ArrayList<>();

    public ItemsGui(GameBridge bridge)
    {
        this.bridge = bridge;
        setTitle("Поиск предметов — ближайшее хранилище");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        JPanel body = new JPanel(new BorderLayout(6, 6));
        body.setBackground(new Color(20, 22, 26));
        body.setBorder(new EmptyBorder(10, 10, 10, 10));

        // ---- search row ----
        JPanel searchRow = new JPanel(new BorderLayout(6, 0));
        searchRow.setOpaque(false);
        searchRow.add(new JLabel("Поиск: "), BorderLayout.WEST);
        search.setPreferredSize(new java.awt.Dimension(0, 24));
        search.setBackground(new Color(35, 38, 44));
        search.setForeground(new Color(240, 240, 240));
        search.setCaretColor(Color.WHITE);
        search.setBorder(new EmptyBorder(2, 6, 2, 6));
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener()
        {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refreshList(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refreshList(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refreshList(); }
        });
        searchRow.add(search, BorderLayout.CENTER);
        body.add(searchRow, BorderLayout.NORTH);

        // ---- list ----
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(12);
        list.setBackground(new Color(28, 30, 36));
        list.setForeground(new Color(230, 230, 230));
        list.setSelectionBackground(new Color(90, 130, 220));
        list.setSelectionForeground(Color.WHITE);
        list.setFont(new Font("Arial", Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(new LineBorder(new Color(70, 74, 82)));
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setPreferredSize(new java.awt.Dimension(460, 260));
        body.add(scroll, BorderLayout.CENTER);

        // ---- buttons + status bar ----
        JPanel bottom = new JPanel(new BorderLayout(6, 6));
        bottom.setOpaque(false);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttonPanel.setOpaque(false);
        findButton.setOpaque(true);
        findButton.setFont(new Font("Arial", Font.BOLD, 13));
        clearButton.setFont(new Font("Arial", Font.PLAIN, 12));
        reloadButton.setFont(new Font("Arial", Font.PLAIN, 12));
        reloadButton.setToolTipText("Обновить список из контента игры");
        findButton.addActionListener(e -> applySelected());
        clearButton.addActionListener(e -> clearWanted());
        reloadButton.addActionListener(e -> reloadList());
        buttonPanel.add(findButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(reloadButton);
        bottom.add(buttonPanel, BorderLayout.CENTER);

        statusLabel.setOpaque(true);
        statusLabel.setBackground(new Color(14, 15, 18));
        statusLabel.setForeground(new Color(200, 200, 210));
        statusLabel.setBorder(new EmptyBorder(8, 10, 8, 10));
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        bottom.add(statusLabel, BorderLayout.SOUTH);

        body.add(bottom, BorderLayout.SOUTH);

        add(body, BorderLayout.CENTER);

        list.addMouseListener(new java.awt.event.MouseAdapter()
        {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e)
            {
                if (e.getClickCount() == 2) applySelected();
            }
        });

        setMinimumSize(new java.awt.Dimension(500, 380));
        setSize(500, 400);
        setLocationRelativeTo(null);

        statusTimer = new Timer(500, e -> updateStatus());
        statusTimer.start();

        // ensure the window exposes typed keyboard input
        setFocusableWindowState(true);

        reloadList();
    }

    private Timer statusTimer;

    /** Reload the searchable list from the live game content. */
    private void reloadList()
    {
        bridge.reloadItemList();
        allItems = bridge.getItemList();
        refreshList();
    }

    /** Re-filter the list by the current search string. */
    private void refreshList()
    {
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        model.clear();
        List<ItemDef> filtered = allItems.stream()
                .filter(i -> q.isEmpty() || i.name.toLowerCase().contains(q)
                        || i.id.toLowerCase().contains(q))
                .collect(Collectors.toList());
        for (ItemDef item : filtered) model.addElement(item);
        if (allItems.isEmpty())
        {
            statusLabel.setText("Список предметов пуст — игра не загружена или нет контента");
        }
        else if (filtered.isEmpty())
        {
            statusLabel.setText("Ничего не найдено по запросу «" + search.getText() + "»");
        }
    }

    /** Select the currently highlighted item and start the finder. */
    public void applySelected()
    {
        ItemDef sel = list.getSelectedValue();
        if (sel == null)
        {
            statusLabel.setText("Выберите предмет из списка");
            return;
        }
        bridge.setWantedItem(sel.id, sel.name);
        statusLabel.setText("Ищу хранилище: " + sel.name);
        updateStatus();
    }

    public void clearWanted()
    {
        bridge.clearWantedItem();
        statusLabel.setText("Не выбрано предмет");
    }

    private void updateStatus()
    {
        if (!bridge.hasWantedItem())
        {
            statusLabel.setText("Не выбрано предмет");
            return;
        }
        List<ItemHit> hits = bridge.scanItems();
        if (hits.isEmpty())
        {
            statusLabel.setText("«" + bridge.getWantedName() + "» не найдено на карте");
        }
        else
        {
            ItemHit h = hits.get(0);
            String dist = h.distance >= 0 ? String.format("%.1f ед.", h.distance) : "?";
            statusLabel.setText("«" + bridge.getWantedName() + "» — ближе всего: "
                    + dist + " (найдено: " + hits.size() + ", всего: " + h.amount + " шт.)");
        }
    }

    @Override
    public void dispose()
    {
        if (statusTimer != null) statusTimer.stop();
        bridge.clearWantedItem();
        super.dispose();
    }
}
