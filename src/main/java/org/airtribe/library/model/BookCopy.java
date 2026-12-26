package org.airtribe.library.model;

/** One physical item. Only legal state transitions are exposed. */
public class BookCopy {
    private final String id;
    private final String isbn;
    private String branchId;
    private CopyStatus status = CopyStatus.AVAILABLE;

    public BookCopy(String id, String isbn, String branchId) {
        this.id = id;
        this.isbn = isbn;
        this.branchId = branchId;
    }

    public String id() { return id; }
    public String isbn() { return isbn; }
    /** Owning branch; while in transit, the destination. */
    public String branchId() { return branchId; }
    public CopyStatus status() { return status; }

    public void lend() { move(CopyStatus.BORROWED, CopyStatus.AVAILABLE, CopyStatus.ON_HOLD); }
    public void giveBack() { move(CopyStatus.AVAILABLE, CopyStatus.BORROWED); }
    public void hold() { move(CopyStatus.ON_HOLD, CopyStatus.AVAILABLE); }
    public void releaseHold() { move(CopyStatus.AVAILABLE, CopyStatus.ON_HOLD); }
    public void arrive() { move(CopyStatus.AVAILABLE, CopyStatus.IN_TRANSIT); }

    public void dispatchTo(String destinationBranchId) {
        move(CopyStatus.IN_TRANSIT, CopyStatus.AVAILABLE);
        branchId = destinationBranchId;
    }

    private void move(CopyStatus target, CopyStatus... allowedFrom) {
        if (!java.util.List.of(allowedFrom).contains(status)) {
            throw new org.airtribe.library.exception.BusinessRuleException(
                    "Copy " + id + " cannot go from " + status + " to " + target);
        }
        status = target;
    }
}
