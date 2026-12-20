package in.travel.planner;

class Problem extends RuntimeException {
    final int status;
    final String field;

    Problem(int status, String field, String message) {
        super(message);
        this.status = status;
        this.field = field;
    }

    static Problem invalid(String field, String message) { return new Problem(400, field, message); }
    static Problem missing() { return new Problem(404, null, "Record not found."); }
    static Problem conflict(String message) { return new Problem(409, null, message); }
}
