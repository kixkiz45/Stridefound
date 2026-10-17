package edu.pace.laf.browse;

import java.security.Principal;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Load the Browse list and item details after the user signs in. */
@RestController
@RequestMapping("/api/reports")
public class BrowseController {
    private final BrowseService browse;

    public BrowseController(BrowseService browse) {
        this.browse = browse;
    }

    // Get the filters from the URL and use the account from the current session.
    @GetMapping
    public BrowseResults search(@RequestParam Map<String, String> parameters, Principal principal) {
        return browse.search(principal == null ? null : principal.getName(), ReportSearchQuery.from(parameters));
    }

    // Only match number IDs here so the other report routes still work.
    @GetMapping("/{reportId:[0-9]+}")
    public BrowseReport details(@PathVariable Long reportId, Principal principal) {
        return browse.findActive(principal == null ? null : principal.getName(), reportId);
    }
}
