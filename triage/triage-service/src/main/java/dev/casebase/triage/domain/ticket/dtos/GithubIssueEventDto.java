package dev.casebase.triage.domain.ticket.dtos;

/** The part of the "issues" webhook that matters here. */
public record GithubIssueEventDto(String action, Issue issue, Repository repository) {

    private static final int MAX_DESCRIPTION = 20_000;

    public record Issue(int number, String title, String body) {
    }

    public record Repository(String fullName) {
    }

    public TicketRequestDto toTicket() {
        String text = issue.title() + "\n\n" + (issue.body() == null ? "" : issue.body());
        return new TicketRequestDto(text.length() > MAX_DESCRIPTION ? text.substring(0, MAX_DESCRIPTION) : text, null,
            repository.fullName() + "#" + issue.number());
    }
}
