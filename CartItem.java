import java.util.List;

public class CartItem {
    public final Mascot mascot;
    public final boolean rent;
    public final int quantity;
    public final int days;

    public CartItem(Mascot mascot, boolean rent, int quantity, int days) {
        if (mascot == null) throw new IllegalArgumentException("Thiếu mascot");
        if (quantity < 1) throw new IllegalArgumentException("Số lượng phải từ 1 trở lên");
        if (rent && days < 1) throw new IllegalArgumentException("Số ngày thuê phải từ 1 trở lên");
        this.mascot = mascot;
        this.rent = rent;
        this.quantity = quantity;
        this.days = rent ? days : 0;
    }

    public double unitPrice() { return rent ? mascot.rentPrice : mascot.sellPrice; }

    public double lineTotal() { return unitPrice() * quantity * (rent ? days : 1); }

    public String typeText() { return rent ? "Thuê" : "Mua"; }

    public static double total(List<CartItem> items) {
        double t = 0;
        for (CartItem it : items) t += it.lineTotal();
        return t;
    }
}
