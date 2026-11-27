import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class MascotTableModel extends AbstractTableModel {
    private static final String[] COLS = {"Ảnh", "ID", "Tên Mascot", "Loại", "Giá thuê/ngày", "Giá bán", "Số lượng"};
    private static final int THUMB = 64;
    private List<Mascot> data = new ArrayList<>();

    public void setData(List<Mascot> d) {
        data = d;
        fireTableDataChanged();
    }

    public Mascot get(int row) { return data.get(row); }

    @Override public int getRowCount() { return data.size(); }
    @Override public int getColumnCount() { return COLS.length; }
    @Override public String getColumnName(int c) { return COLS[c]; }
    @Override public Class<?> getColumnClass(int c) { return c == 0 ? Icon.class : Object.class; }

    @Override
    public Object getValueAt(int r, int c) {
        Mascot m = data.get(r);
        switch (c) {
            case 0: return ImageUtil.icon(m.imagePath, THUMB, THUMB);
            case 1: return m.id;
            case 2: return m.name;
            case 3: return m.type;
            case 4: return Ui.money(m.rentPrice);
            case 5: return Ui.money(m.sellPrice);
            default: return m.quantity;
        }
    }

    public static JTable newTable(MascotTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(THUMB + 4);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getColumnModel().getColumn(0).setMaxWidth(80);
        t.getColumnModel().getColumn(1).setMaxWidth(50);
        t.getColumnModel().getColumn(6).setMaxWidth(80);
        return t;
    }
}
