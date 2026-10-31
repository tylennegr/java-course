package model;

public class Asset {
    private long id;
    private String ticker;
    private String board;
    private String name;
    private String type;

    public Asset() {
    }

    public Asset(long id, String ticker, String board, String name, String type) {
        this.id = id;
        this.ticker = ticker;
        this.board = board;
        this.name = name;
        this.type = type;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTicker() {
        return ticker;
    }

    public void setTicker(String ticker) {
        this.ticker = ticker;
    }

    public String getBoard() {
        return board;
    }

    public void setBoard(String board) {
        this.board = board;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return "Asset[id=" + id + ", ticker=" + ticker + ", board=" + board + ", name=" + name + ", type=" + type + "]";
    }
}
