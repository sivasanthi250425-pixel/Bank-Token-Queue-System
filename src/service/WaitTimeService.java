package service;

import model.Token;
import model.WaitTimeEstimate;
import util.ValidationUtils;

/**
 * Calculates approximate wait time from the linked-queue position.
 * Customers ahead are divided by the number of free counters.
 */
public class WaitTimeService {
    private final TokenService tokenService;

    public WaitTimeService(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    public WaitTimeEstimate estimate(Token token, int averageServiceMinutes) {
        return estimate(token, averageServiceMinutes, 1);
    }

    public WaitTimeEstimate estimate(Token token, int averageServiceMinutes, int availableCounters) {
        int minutes = ValidationUtils.requirePositiveMinutes(averageServiceMinutes);
        int freeCounters = Math.max(0, availableCounters);
        int effectiveCounters = Math.max(1, freeCounters);

        if (token == null) {
            return new WaitTimeEstimate(null, 0, 0, freeCounters, effectiveCounters, minutes, 0);
        }

        int position = tokenService.getWaitingPosition(token.getTokenId());
        int customersAhead = Math.max(0, position - 1);
        int serviceRounds = (int) Math.ceil((double) customersAhead / effectiveCounters);
        int estimatedMinutes = customersAhead == 0 ? 0 : serviceRounds * minutes;

        return new WaitTimeEstimate(token, position, customersAhead, freeCounters,
                effectiveCounters, minutes, estimatedMinutes);
    }
}
