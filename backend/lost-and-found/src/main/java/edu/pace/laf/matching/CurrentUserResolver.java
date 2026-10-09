package edu.pace.laf.matching;

import java.security.Principal;

import edu.pace.laf.entities.User;
import edu.pace.laf.matching.exceptions.NotSignedInException;
import edu.pace.laf.repositories.UserRepository;

/**
 * Finds the id of the signed-in user from the request principal.
 *
 * <p>Assumes the session principal name is the user's university email, which is how the
 * Story 1 login signs users in. If the login flow later stores the id directly, only this
 * class needs to change.</p>
 */
public class CurrentUserResolver {

    private final UserRepository users;

    public CurrentUserResolver(UserRepository users) {
        this.users = users;
    }

    public Long requireUserId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new NotSignedInException();
        }
        return users.findByEmail(principal.getName())
                .map(User::getId)
                .orElseThrow(NotSignedInException::new);
    }
}
