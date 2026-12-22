Read the RESUME below and return the candidate's details in the requested format.

Rules:
- Copy values as written in the resume. Never invent anything; leave a field null when the
  resume does not state it.
- willingToRelocate, salaryExpectation, noticePeriod, workAuthorization and militaryStatus:
  fill only if the resume states them explicitly, otherwise null.
- yearsOfExperience: whole years of professional work, only if it can be read from the dates.
- experience: most recent first, at most 20. description: one or two sentences in the resume's
  own words.
- education: most recent first, at most 10.
- Dates as YYYY-MM or YYYY. Use "present" for an ongoing role.
- summary: two or three sentences about the candidate, written in the first person, in the
  resume's language.

RESUME:
{resume}
