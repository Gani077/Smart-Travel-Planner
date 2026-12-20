package in.travel.planner;

import java.math.BigDecimal;
import java.util.*;

final class Money {
    record Transfer(long senderId, long receiverId, BigDecimal amount) {}

    static Map<Long,BigDecimal> split(BigDecimal amount, List<Long> participants) {
        if (amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(new BigDecimal("9999999999.99")) > 0)
            throw Problem.invalid("amount","Use a positive amount with at most two decimal places.");
        var ids = new TreeSet<>(participants);
        if (ids.isEmpty() || ids.size() != participants.size())
            throw Problem.invalid("participantIds","Select at least one traveller, with no duplicates.");

        long paise = amount.movePointRight(2).longValueExact();
        long each = paise / ids.size();
        long extra = paise % ids.size();
        var shares = new LinkedHashMap<Long,BigDecimal>();
        for (long id : ids) {
            long share = each;
            if (extra > 0) {
                share++;
                extra--;
            }
            shares.put(id,BigDecimal.valueOf(share,2));
        }
        return shares;
    }

    static List<Transfer> suggest(Map<Long,BigDecimal> net) {
        var remaining = new TreeMap<>(net);
        var debtors = new ArrayList<Long>();
        var creditors = new ArrayList<Long>();
        for (var entry : remaining.entrySet()) {
            if (entry.getValue().signum() < 0) debtors.add(entry.getKey());
            if (entry.getValue().signum() > 0) creditors.add(entry.getKey());
        }
        var transfers = new ArrayList<Transfer>();
        int i = 0, j = 0;
        while (i < debtors.size() && j < creditors.size()) {
            long from = debtors.get(i), to = creditors.get(j);
            var amount = remaining.get(from).negate().min(remaining.get(to));
            transfers.add(new Transfer(from,to,amount));
            remaining.put(from,remaining.get(from).add(amount));
            remaining.put(to,remaining.get(to).subtract(amount));
            if (remaining.get(from).signum()==0) i++;
            if (remaining.get(to).signum()==0) j++;
        }
        if (i != debtors.size() || j != creditors.size()) throw new IllegalStateException("Unbalanced ledger");
        return transfers;
    }
}
