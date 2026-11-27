public class OutOfStockException extends Exception {
    private final int mascotId;
    private final int requestedQuantity;

    public OutOfStockException(int mascotId, int requestedQuantity) {
        super("Mascot (ID " + mascotId + ") không đủ số lượng: yêu cầu "
                + requestedQuantity + " (hoặc mascot đã bị xóa)!");
        this.mascotId = mascotId;
        this.requestedQuantity = requestedQuantity;
    }

    public int getMascotId() { return mascotId; }

    public int getRequestedQuantity() { return requestedQuantity; }
}
