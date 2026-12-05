package validators;

import domain.CererePrietenie;

/**
 * Validates {@link CererePrietenie} entities before persistence operations.
 */
public class CererePrietenieValidator implements Validator<CererePrietenie> {

    /**
     * Validates a friend request entity.
     *
     * @param entity the friend request to validate
     * @throws ValidationException if the request or any of its required fields is invalid
     */
    @Override
    public void validate(CererePrietenie entity) throws ValidationException {
        if (entity == null) {
            throw new ValidationException("Cererea de prietenie nu poate fi null");
        }
        if (entity.getFrom() == null || entity.getTo() == null) {
            throw new ValidationException("Utilizatorii din cererea de prietenie nu pot fi null");
        }
        if (entity.getFrom().getId() == null || entity.getTo().getId() == null) {
            throw new ValidationException("ID-ul utilizatorilor nu poate fi null");
        }
        if (entity.getFrom().getId().equals(entity.getTo().getId())) {
            throw new ValidationException("Un utilizator nu isi poate trimite cerere de prietenie sie insusi");
        }
        if (entity.getStatus() == null) {
            throw new ValidationException("Statusul cererii nu poate fi null");
        }
        if (entity.getDate() == null) {
            throw new ValidationException("Data cererii nu poate fi null");
        }
    }
}