import type { BlogContent } from "../../lib/blog";

/*
 * Blog articles, in English.
 *
 * Same writing rules as the French module and the rest of the site: no figure
 * we cannot show, no customer named, no testimonial (CDC §8.3); whatever is
 * said about the product describes real API behaviour; every document example
 * is a made-up specimen, never a real document.
 */

export const posts: BlogContent = {
  "decisions-with-reasons": {
    category: "Decisions",
    title: "A decision without reasons is only a verdict",
    description:
      "Approving or declining is not enough. What makes an identity verification useful is what it leaves on file: reasons that are readable, stable and verifiable.",
    takeaways: [
      "A score on its own cannot be explained to a customer, to an analyst or to an auditor.",
      "A blurry photo and a forged document are not the same event, and they should not produce the same answer.",
      "A useful reason is short, stable, free of personal data, and tied to the version of the rules that produced it.",
    ],
    sections: [
      {
        id: "score",
        title: "The score, a false friend",
        blocks: [
          {
            type: "p",
            text: "Many verification systems return a number: a value between zero and one, or a mark out of a hundred. The number is reassuring because it looks like a measurement. But it answers none of the questions you will be asked next.",
          },
          {
            type: "p",
            text: "The declined customer asks what to fix. The analyst who picks up the case asks where to look. The auditor, two years later, asks why this person became your customer. To all three questions, a score gives the same answer: nothing.",
          },
          {
            type: "highlight",
            text: "A score tells you how sure the machine is. It does not tell you what it is sure of.",
          },
        ],
      },
      {
        id: "readers",
        title: "Three readers, three needs",
        blocks: [
          {
            type: "p",
            text: "An identity decision is read by at least three people, at three different moments.",
          },
          {
            type: "steps",
            items: [
              {
                title: "Support, straight away",
                text: "They need to tell the customer what to do: retake the photo, present a document that is still valid, use a different document. Without a reason, all they can suggest is trying again.",
              },
              {
                title: "The analyst, within the hour",
                text: "A case sent to review with no explanation means checking everything again. With the reason, the analyst goes straight to the gap: a borderline face comparison, a partly read machine readable zone, a missing mandatory field.",
              },
              {
                title: "The audit, much later",
                text: "The question is no longer whether the decision was right, but whether you can show how it was reached. The case file has to speak for itself, without the memory of those who handled it.",
              },
            ],
          },
        ],
      },
      {
        id: "events",
        title: "A blurry photo is not fraud",
        blocks: [
          {
            type: "p",
            text: "The costliest confusion is to file every failure in the same box. An unreadable image, an expired document and a face that does not match are three different events. They call for three different answers.",
          },
          {
            type: "table",
            caption: "Four situations, four answers",
            columns: ["What happened", "The right answer", "Why"],
            rows: [
              [
                "The photo is blurry, cropped or covered by glare",
                "Ask for a new capture, on the spot",
                "There is nothing to judge yet. The person is still there, so make use of it.",
              ],
              [
                "The document has expired or is not supported",
                "Decline, with the reason",
                "The check is deterministic. No human review will make the document valid.",
              ],
              [
                "The resemblance is uncertain, a reading is incomplete",
                "Hand the case to an analyst",
                "The doubt is legitimate. This is exactly where a human eye adds something.",
              ],
              [
                "Every check agrees",
                "Approve",
                "And keep the reasons anyway: an approval needs justifying as much as a refusal.",
              ],
            ],
          },
          {
            type: "p",
            text: "Treating a failed photo as a fraud attempt has two effects. You lose an honest customer, and your fraud statistics become unusable, because they now mix shaky hands with forged documents.",
          },
        ],
      },
      {
        id: "good-reason",
        title: "What a good reason looks like",
        blocks: [
          {
            type: "p",
            text: "A reason is not a sentence written for the occasion. It is a short code, picked from a known list. Four properties make it usable.",
          },
          {
            type: "list",
            items: [
              "**It is stable.** The same gap always produces the same code, which lets you count, compare and automate what happens next.",
              "**It carries no personal data.** It can therefore be logged, shown to support and sent in a notification with no special care.",
              "**It names a check, not an impression.** Expired document, inconsistent machine readable zone, presence not confirmed: each reason points to a precise check that can be run again.",
              "**It is dated by its rules.** Thresholds change. Keeping the version of the rules applied lets you explain an old decision with the criteria of the time, not with today’s.",
            ],
          },
          {
            type: "p",
            text: "That last property is the one most often forgotten. A resemblance threshold adjusted in March should not make January’s cases impossible to explain.",
          },
        ],
      },
      {
        id: "human-review",
        title: "Human review needs limits too",
        blocks: [
          {
            type: "p",
            text: "Giving an analyst the last word is healthy, provided you say on what. A borderline resemblance is open to discussion: two reasonable people can look at both portraits and decide. An expired document is not.",
          },
          {
            type: "p",
            text: "A serious system therefore separates the doubts a review can lift from the evidence it cannot replace. If an analyst could approve a case whose document has expired, review would no longer be a control but a back door. And every human intervention should leave the same trail as an automated decision: who, when, and for what reason.",
          },
        ],
      },
      {
        id: "questions",
        title: "Five questions to ask a vendor",
        blocks: [
          {
            type: "p",
            text: "Before choosing a verification solution, ask for a demonstration on a declined case rather than an approved one. Then ask these questions.",
          },
          {
            type: "list",
            ordered: true,
            items: [
              "What does my system receive when a verification fails: a score, or an outcome with its reasons?",
              "Is an unusable photo retaken during the flow, or counted as a refusal?",
              "Is the list of reasons documented and versioned?",
              "For an old case, can I find the version of the rules that applied?",
              "What is an analyst allowed to approve, and what is off limits?",
            ],
          },
          {
            type: "p",
            text: "The answers say more about a product than any accuracy rate displayed on a home page.",
          },
        ],
      },
    ],
  },

  "reading-the-mrz": {
    category: "Document reading",
    title: "The machine readable zone does not prove authenticity",
    description:
      "The machine readable zone fits in a few dozen characters and a piece of primary-school arithmetic. Here is how it works, what it proves, and what it will never prove.",
    takeaways: [
      "The machine readable zone repeats the document’s data in a format any machine can read, with check digits.",
      "Those digits catch a misread or a clumsy alteration. They do not prove the document is genuine: the calculation is public.",
      "The name in the zone and the printed name often differ for legitimate reasons. Comparing them takes tolerance, not strict equality.",
    ],
    sections: [
      {
        id: "written-twice",
        title: "A document written twice",
        blocks: [
          {
            type: "p",
            text: "Look at the bottom of a passport’s identity page. Two lines of capitals, digits and chevrons, in a stiff typeface that seems to come from another era. This is the machine readable zone, or MRZ.",
          },
          {
            type: "p",
            text: "It dates from a time when machines read poorly. Its typeface and its reduced alphabet were chosen so that a basic optical reader would not confuse one character with another. Its format is set by an international standard, Doc 9303 of the International Civil Aviation Organization, and it is the same whatever the issuing country.",
          },
          {
            type: "p",
            text: "The idea is simple: the document is written twice. Once for people, with labels, accents and a layout specific to each country. Once for machines, always in the same place and in the same order.",
          },
        ],
      },
      {
        id: "formats",
        title: "Three formats, one alphabet",
        blocks: [
          {
            type: "p",
            text: "The standard defines three layouts, depending on the size of the document.",
          },
          {
            type: "table",
            caption: "The three machine readable zone formats",
            columns: ["Format", "Documents", "Zone"],
            rows: [
              ["TD3", "Passports", "2 lines of 44 characters"],
              ["TD1", "Cards the size of a bank card", "3 lines of 30 characters"],
              ["TD2", "Cards and permits of intermediate size", "2 lines of 36 characters"],
            ],
          },
          {
            type: "p",
            text: "The alphabet does not change: the twenty-six unaccented capitals, the ten digits, and the chevron `<`, which serves both as a space and as padding. Nothing else. No lower case, no hyphen, no apostrophe.",
          },
          {
            type: "specimen",
            label: "Fictitious specimen · TD3 format",
            lines: [
              "P<UTOSPECIMEN<<MARIE<CLAIRE<<<<<<<<<<<<<<<<<",
              "SP00000012UTO8507147F3001019<<<<<<<<<<<<<<02",
            ],
            caption:
              "First line: document type, issuing state, surname, then given names after two chevrons. Second line: document number, nationality, date of birth, sex, expiry date and an optional field. This document does not exist: UTO stands for Utopia, the imaginary country used in the standard’s examples.",
          },
        ],
      },
      {
        id: "check-digit",
        title: "The check digit, primary-school arithmetic",
        blocks: [
          {
            type: "p",
            text: "Several fields in the zone are followed by one extra digit: the document number, the date of birth, the expiry date. That digit is calculated from the field it follows, in three steps.",
          },
          {
            type: "list",
            ordered: true,
            items: [
              "Each character gets a value. A digit is worth itself, letters run from 10 for A to 35 for Z, and the chevron is worth 0.",
              "Each value is multiplied by a weight. The weights repeat in the order 7, 3, 1.",
              "The products are added up. The check digit is the remainder when that sum is divided by 10.",
            ],
          },
          {
            type: "p",
            text: "Take the specimen’s date of birth, 14 July 1985. The zone writes it `850714`.",
          },
          {
            type: "table",
            dense: true,
            caption: "Calculating the check digit of 850714",
            columns: ["Character", "Value", "Weight", "Product"],
            rows: [
              ["8", "8", "7", "56"],
              ["5", "5", "3", "15"],
              ["0", "0", "1", "0"],
              ["7", "7", "7", "49"],
              ["1", "1", "3", "3"],
              ["4", "4", "1", "4"],
              ["Sum", "", "", "127"],
            ],
          },
          {
            type: "p",
            text: "127 divided by 10 leaves a remainder of 7. The zone therefore carries `8507147`, as on the specimen. If a reader mistakes the 1 for a 7, or if someone alters the year, the sum changes and the digit no longer adds up.",
          },
          {
            type: "p",
            text: "On a passport, a final digit runs the same calculation over all the protected fields of the second line. Changing one field therefore means recalculating two digits, not one.",
          },
        ],
      },
      {
        id: "proof",
        title: "What the zone proves, and what it does not",
        blocks: [
          {
            type: "p",
            text: "The check digit was designed to catch reading errors, and it does that very well. As a side effect it also catches lazy forgeries: whoever scratches out a date without touching the zone gives themselves away.",
          },
          {
            type: "p",
            text: "But the calculation is public, and it fits on the back of an envelope. A careful forger recalculates the digits in a few minutes. A zone whose checks all add up proves one thing only: it is consistent with itself.",
          },
          {
            type: "highlight",
            text: "A valid zone does not say the document is genuine. An invalid zone almost always says something is wrong.",
          },
          {
            type: "p",
            text: "Its real value appears when it is set against the rest. Is the date of birth in the zone the one printed higher up? Is the number the same? Does the name match? A document tells the same story in two places, and a gap between the two versions is a far more telling signal than a check digit on its own.",
          },
          {
            type: "note",
            title: "A limit worth knowing",
            text: "On a passport, the name sits on the first line, which carries no check digit. The final digit only covers fields of the second line. An altered name in the zone can therefore only be detected by comparing it with the printed name.",
          },
        ],
      },
      {
        id: "names",
        title: "The trouble with names",
        blocks: [
          {
            type: "p",
            text: "Comparing two dates is easy. Comparing two names is much harder, because the zone cannot write a name as it is.",
          },
          {
            type: "list",
            items: [
              "**Accents disappear.** É becomes E, and some letters are transcribed as two characters: Ü may become UE, Ø may become OE.",
              "**Hyphens and apostrophes do not exist.** A double-barrelled name is written with a chevron in place of the hyphen.",
              "**Space is rationed.** On a passport, the surname and given names share 39 characters. A long name is truncated, and the last given names sometimes vanish entirely.",
              "**The order is imposed.** The surname comes first, then two chevrons, then the given names, whatever the custom of the issuing country.",
            ],
          },
          {
            type: "p",
            text: "The consequence is counter-intuitive: a difference between the printed name and the name in the zone is often perfectly normal. Demanding strict equality, character for character, means turning away people whose only fault is having three given names.",
          },
          {
            type: "p",
            text: "A sound comparison first normalises both versions, then accepts that the zone may be a shortened form of the printed name. What it does not accept is the zone saying something else. A truncated name is the beginning of a name, not a different name.",
          },
        ],
      },
      {
        id: "failures",
        title: "Unreadable, inconsistent, contradictory: three distinct failures",
        blocks: [
          {
            type: "p",
            text: "When the zone causes trouble, everything depends on the kind of trouble.",
          },
          {
            type: "steps",
            items: [
              {
                title: "The zone cannot be read",
                text: "A finger covers it, glare runs across it, the photo is cropped too high. This is first of all a capture problem, not a sign of fraud. But until the zone has been read, the document has not been checked, and the case cannot be approved as it stands.",
              },
              {
                title: "The check digits do not add up",
                text: "Either the reading got a character wrong, or the zone has been modified. In both cases its data is unreliable and should not be used as a reference.",
              },
              {
                title: "The zone contradicts the printed area",
                text: "Both read well, but they do not tell the same story. This is the most serious case, and the one that deserves to be flagged explicitly to whoever picks up the file.",
              },
            ],
          },
          {
            type: "p",
            text: "Filing these three situations under a single error message deprives the analyst of the information they need. Naming them separately tells them where to look.",
          },
        ],
      },
    ],
  },

  "liveness-beyond-the-selfie": {
    category: "Biometrics",
    title: "A selfie does not prove presence",
    description:
      "Comparing two faces answers one question. Knowing whether a person is really in front of the camera is another. Mixing them up is the most common mistake in remote verification.",
    takeaways: [
      "Face comparison says two images look alike. It does not say where the second one came from.",
      "An attack can target the camera, with a photo or a screen, or bypass it, with an injected video feed.",
      "Presence is checked before comparison, and an uncertain resemblance goes to a person rather than to a threshold.",
    ],
    sections: [
      {
        id: "two-questions",
        title: "Two questions that get confused",
        blocks: [
          {
            type: "p",
            text: "A remote identity verification asks the face two questions. The first: is this the face of the portrait printed on the document? The second: does this face belong to a person who is here, now, in front of the device?",
          },
          {
            type: "p",
            text: "Comparison answers the first. It takes two images and measures how alike they are. It knows nothing about how the second image was produced. A profile picture lifted from the internet looks exactly like its owner.",
          },
          {
            type: "highlight",
            text: "Resemblance is a property of the image. Presence is a property of the moment.",
          },
          {
            type: "p",
            text: "Until the second question has been answered, the first is worth nothing. A system that compares without checking presence only confirms that the fraudster has a good photo of the victim.",
          },
        ],
      },
      {
        id: "attacks",
        title: "Two families of attack",
        blocks: [
          {
            type: "p",
            text: "Attempts to fool a face check fall into two families, and they do not call for the same defences.",
          },
          {
            type: "steps",
            items: [
              {
                title: "Showing the camera something else",
                text: "A printed portrait, a photo displayed on a second phone, a video replayed on a tablet, a mask. The camera works normally, but what it films is not a person. Specialists call this a presentation attack.",
              },
              {
                title: "Replacing the camera",
                text: "Here nothing is held up to the lens. Software poses as the camera and supplies a feed prepared in advance, or generated on the fly. This is the injection attack, and it is fought elsewhere: on the side of the device and the session, not only the image.",
              },
            ],
          },
          {
            type: "p",
            text: "The distinction matters, because an excellent defence against the first family can be blind to the second. An injected image has no screen glare and no paper edge. As far as the pixels are concerned, it is flawless.",
          },
        ],
      },
      {
        id: "signals",
        title: "What a presence check looks at",
        blocks: [
          {
            type: "p",
            text: "A presence check looks for the cues a real scene produces and a reproduction struggles to imitate: the depth of a face, the way light falls on it, the consistency of movement from one frame to the next. Some checks ask the person for a gesture. Others ask for nothing and work from a short sequence.",
          },
          {
            type: "p",
            text: "None of these methods is infallible. That is why a serious check also relies on what surrounds the image.",
          },
          {
            type: "list",
            items: [
              "**Is the browser driven by a program?** A human session and an automated one do not leave the same traces.",
              "**Is the camera a real camera?** A virtual camera is the basic tool of injection.",
              "**How many attempts has this device already made?** A fraudster tries, adjusts and tries again. An honest customer does not keep hammering away.",
            ],
          },
          {
            type: "p",
            text: "Taken one by one, these signals prove nothing. Put together with the analysis of the image, they build a context.",
          },
        ],
      },
      {
        id: "order",
        title: "The order of the checks is not a detail",
        blocks: [
          {
            type: "p",
            text: "Presence is checked first. Comparison comes next, and it must bear on the face whose presence has just been established. Comparing one image while another is used to prove presence opens a gap: nothing guarantees any longer that the face compared is that of the person present.",
          },
          {
            type: "p",
            text: "The same logic applies to consent. The image of a face is biometric data, among the most sensitive there is. The person must know what is about to be done, and agree to it, before the camera opens. If they refuse, nothing should be captured.",
          },
        ],
      },
      {
        id: "threshold",
        title: "The threshold, a trade-off nobody likes to explain",
        blocks: [
          {
            type: "p",
            text: "A face comparison does not return a yes or a no. It returns a degree of resemblance, and someone has to decide the level at which it is accepted. Setting the bar high turns away more impostors and refuses more legitimate customers: those who have aged since the document was issued, changed their glasses, or whose portrait is simply badly printed. Setting it low does the opposite.",
          },
          {
            type: "p",
            text: "No setting removes both errors at once. So be wary of a single accuracy rate: it says neither which population it was measured on, nor which of the two errors was favoured.",
          },
          {
            type: "p",
            text: "The most honest answer is not to force the decision. Above one threshold, the case passes. Below another, it is declined. Between the two lies a grey zone, and that zone belongs to a human being, who looks at both portraits and decides.",
          },
          {
            type: "note",
            title: "A word on standards",
            text: "ISO/IEC 30107 provides the vocabulary and the method for evaluating presentation attack detection. It is useful for comparing solutions, provided you ask for the test report itself and not a simple statement of compliance.",
          },
        ],
      },
      {
        id: "after",
        title: "And after the first verification?",
        blocks: [
          {
            type: "p",
            text: "Once a person has been verified with their document, their face can serve as a reference from then on. Before a large transfer, a change of contact details or an account recovery, it is enough to confirm that the person present is the one who was verified. No document is requested again.",
          },
          {
            type: "p",
            text: "The same rules then apply, in the same order: consent, presence, then comparison. The only difference is the reference image. It is no longer a portrait printed on a document, but a face already recognised as real.",
          },
        ],
      },
    ],
  },

  "capture-quality-and-drop-off": {
    category: "Customer journey",
    title: "A verification is won or lost at the moment of capture",
    description:
      "Before it is a fraud problem, remote onboarding is a photography problem. Seven principles so that an honest customer reaches the end of the flow.",
    takeaways: [
      "A customer who gives up is not a fraudster turned away: it is a customer lost, and one who appears in no fraud report.",
      "Image quality is checked during capture, while the person still has the document in hand.",
      "A useful message says what is wrong and how to fix it, in the person’s own language.",
    ],
    sections: [
      {
        id: "photography",
        title: "A photography problem",
        blocks: [
          {
            type: "p",
            text: "We ask someone to photograph a small shiny rectangle, covered in reflective film, with a phone held in one hand, often in the evening, under a ceiling light. Then we are surprised that the image is blurry.",
          },
          {
            type: "p",
            text: "The person is not at fault. An identity document is a hard object to photograph: its security features are designed precisely to react to light. A verification flow that ignores this treats its customers as suspects from the first failed photo.",
          },
          {
            type: "highlight",
            text: "Every avoidable retake is one more chance for the customer to close the tab.",
          },
        ],
      },
      {
        id: "silent-cost",
        title: "The cost that shows up nowhere",
        blocks: [
          {
            type: "p",
            text: "A refusal leaves a trace. A drop-off leaves none: the person closes the page, and the case stays open until it expires. No alert, no reason, no line in the monthly report.",
          },
          {
            type: "p",
            text: "That is what makes drop-off dangerous. A team that only tracks its approvals and refusals can believe its flow is excellent while some of its customers never reach the decision at all.",
          },
        ],
      },
      {
        id: "principles",
        title: "Seven principles for a flow that gets completed",
        blocks: [
          {
            type: "steps",
            items: [
              {
                title: "Install nothing",
                text: "A link that opens in the phone’s browser is enough. Every step added before the first photo, a download or an account creation, is one more reason to give up.",
              },
              {
                title: "Explain before you ask",
                text: "Say what will be photographed, why, and what will be done with it. Consent is not a formality to rush through: it is the moment the person decides to trust you.",
              },
              {
                title: "Check the image straight away",
                text: "Sharpness, glare, framing: these flaws can be detected at capture. Reporting them three minutes later, or the next day by email, means asking the person to start all over again.",
              },
              {
                title: "Say what is wrong",
                text: "“Photo rejected” helps nobody. “Glare is hiding the expiry date, tilt the document slightly” makes the next attempt succeed.",
              },
              {
                title: "Do not punish an honest mistake",
                text: "A blurry photo is not a fraud attempt and should not be counted as one. Confusing it with a risk signal distorts both the experience and the statistics.",
              },
              {
                title: "Speak the person’s language",
                text: "The flow follows the browser’s language, with no selection screen first. A misunderstood instruction produces a bad photo.",
              },
              {
                title: "Say what is left",
                text: "The document, then the face, then the result. Someone who knows two steps remain finishes them more willingly than someone who has no idea where they are heading.",
              },
            ],
          },
        ],
      },
      {
        id: "retake",
        title: "A retake is not a refusal",
        blocks: [
          {
            type: "p",
            text: "The most useful distinction in a verification flow fits in one sentence: an unusable image is not a decision. Until the document has been read, there is nothing to approve or decline. There is only a photo to take again.",
          },
          {
            type: "p",
            text: "This assumes the system can tell the difference between what it cannot see and what it sees and does not accept. An expiry date hidden by glare calls for a new capture. An expiry date that is readable and in the past calls for a refusal. The two situations look alike on a dashboard. They have nothing in common for the person concerned.",
          },
          {
            type: "p",
            text: "A limit is needed too. An unlimited number of retakes offers a testing ground to anyone hunting for the photo that will pass. A reasonable cap, followed by a clear outcome, protects the flow without penalising clumsiness.",
          },
        ],
      },
      {
        id: "measure",
        title: "What to measure",
        blocks: [
          {
            type: "p",
            text: "The approval rate says almost nothing about the quality of a flow. These five measures say more.",
          },
          {
            type: "table",
            caption: "Five measures of a verification flow",
            columns: ["Measure", "What it reveals"],
            rows: [
              ["Completion by step", "The exact place where people stop: consent, front, back or face."],
              ["Retakes per capture", "An unclear instruction, or a quality check that is too strict."],
              [
                "Time from opening the link to the decision",
                "The real length of the flow, from the customer’s point of view.",
              ],
              [
                "Share of cases sent to review",
                "The load that falls on your team, and the wait imposed on the customer.",
              ],
              [
                "Refusal reasons, by frequency",
                "What is fraud, and what is simply a document that is not supported.",
              ],
            ],
          },
          {
            type: "p",
            text: "Tracked over time, these measures turn an impression, that the flow is too long, into a finding you can act on.",
          },
        ],
      },
      {
        id: "balance",
        title: "Smoothness and rigour are not opposites",
        blocks: [
          {
            type: "p",
            text: "Identity verification is often presented as a trade-off: more control, therefore more friction. That is true of badly placed checks. It is not true of well-designed ones.",
          },
          {
            type: "p",
            text: "Flagging glare at the moment of capture improves the customer’s experience and the quality of the reading at the same time. Separating retakes from refusals reduces drop-off and cleans up the fraud statistics. The safest flows are rarely the most painful. They are the ones where every request made of the customer has a reason, and where that reason is stated.",
          },
        ],
      },
    ],
  },

  "aml-screening-false-positives": {
    category: "Compliance",
    title: "Screening: a match is not a verdict of guilt",
    description:
      "Sanctions, politically exposed persons, close associates: what screening looks for, why namesakes fool it, and how to resolve an alert without spending the day on it.",
    takeaways: [
      "Verifying an identity and screening a person answer two different questions. The second only makes sense once the first is settled.",
      "A sanction prohibits. Political exposure calls for vigilance. Treating them the same way is a mistake in both directions.",
      "An alert is resolved with secondary identifiers, and the conclusion is kept: who concluded, when, and why.",
    ],
    sections: [
      {
        id: "two-questions",
        title: "Who is this, and should you be concerned?",
        blocks: [
          {
            type: "p",
            text: "Identity verification answers one question: is this person who they claim to be? Screening asks a second: knowing who they are, is there a reason not to enter into a relationship with them, or to do so with care?",
          },
          {
            type: "p",
            text: "The order matters. Screening a declared name without verifying it amounts to searching the lists for the name the person chose to give you. Screening comes into its own when it bears on an established identity: a name read from a document, a checked date of birth, a known nationality.",
          },
        ],
      },
      {
        id: "categories",
        title: "What is being looked for",
        blocks: [
          {
            type: "table",
            caption: "The categories of a screening",
            columns: ["Category", "What it covers", "What it implies"],
            rows: [
              [
                "Sanctions",
                "People subject to restrictive measures or an asset freeze",
                "A prohibition. The relationship cannot be entered into.",
              ],
              [
                "Politically exposed persons",
                "People who hold or have held a prominent public function",
                "Not a prohibition: enhanced vigilance, particularly on the source of funds.",
              ],
              [
                "Relatives and close associates",
                "Known family and business relationships of an exposed person",
                "The same vigilance, because those close to someone can act as intermediaries.",
              ],
              [
                "Debarments and offences",
                "People excluded from public contracts or funding, or linked to criminal matters",
                "A piece of context, to be weighed against your own activity.",
              ],
            ],
          },
          {
            type: "p",
            text: "The most common confusion is to treat a politically exposed person as a sanctioned one. A former minister is entitled to open an account. What is asked of you is to know who you are dealing with and to adapt your level of vigilance.",
          },
        ],
      },
      {
        id: "names",
        title: "Why names mislead",
        blocks: [
          {
            type: "p",
            text: "A sanctions list is, for the most part, a list of names. And a name is a very poor identifier.",
          },
          {
            type: "list",
            items: [
              "**Namesakes.** The more common a name, the more likely it also belongs to somebody else.",
              "**Transliterations.** A name originally written in Arabic, Cyrillic or Chinese has several Latin spellings, all of them correct.",
              "**Aliases.** Lists record names in use, former names and variants, which multiply the opportunities for a match.",
              "**Order and composition.** Surname then given name, given name then surname, double-barrelled names, particles: two records for the same person do not always look alike.",
            ],
          },
          {
            type: "p",
            text: "To avoid missing a true match despite these variations, a screening engine compares approximately. That is necessary. It is also what produces false alerts: by accepting that one name may resemble another without being identical, you accept flagging people who have nothing to do with the record.",
          },
        ],
      },
      {
        id: "threshold",
        title: "The threshold: two ways of being wrong",
        blocks: [
          {
            type: "p",
            text: "Each match receives a similarity score, and a threshold decides what reaches an analyst. Setting that threshold means choosing between two errors.",
          },
          {
            type: "p",
            text: "Too low, and it drowns the team in pointless alerts. The danger is not only the time lost. An analyst who dismisses namesakes all day long ends up dismissing without looking, and the true match goes through with the rest.",
          },
          {
            type: "p",
            text: "Too high, and it lets through a designated person whose name was spelt differently. This error is rarer, and far more serious.",
          },
          {
            type: "highlight",
            text: "Good screening does not try to eliminate alerts. It tries to make each one quick to resolve.",
          },
        ],
      },
      {
        id: "qualify",
        title: "Resolving an alert in a few minutes",
        blocks: [
          {
            type: "p",
            text: "What separates a usable alert from a painful one is what it brings with it. A name and a score are not enough. The analyst needs to see, side by side, what agrees and what differs.",
          },
          {
            type: "list",
            items: [
              "**The date of birth.** This is the most effective discriminator. A namesake born twenty years earlier is ruled out at a glance.",
              "**Nationality and country of residence.** A difference is not enough to dismiss a match, but it carries weight.",
              "**The category and the originating list.** A sanctions record and a mention of political exposure are not handled with the same urgency.",
              "**The source and its date.** A match must be traceable and verifiable at the place it came from.",
            ],
          },
          {
            type: "p",
            text: "The practical lesson is simple: the more complete the identity submitted, the more precise the result. Screening a name alone guarantees a long list of namesakes. Screening a name, a date of birth and a nationality cuts that list down to what truly deserves a look.",
          },
        ],
      },
      {
        id: "record",
        title: "A conclusion is kept",
        blocks: [
          {
            type: "p",
            text: "Dismissing an alert is a decision, just as confirming one is. It has to leave a trail: who concluded, on what date, for what reason. A conclusion based on a different date of birth can be verified. An alert closed without comment cannot.",
          },
          {
            type: "p",
            text: "That trail serves twice. It lets you justify the decision if it is challenged. And it saves repeating the same work when the same person is screened again.",
          },
          {
            type: "p",
            text: "Because a screening is a snapshot. It says what the lists contained on a given date, and lists change. A result with no match holds for the moment it was obtained. That is why the date and the source of each lookup are part of the case file.",
          },
          {
            type: "note",
            title: "What screening does not do",
            text: "It does not decide for you. A tool flags, explains and records. The risk assessment, the reports and the decision to enter into a relationship remain your institution’s.",
          },
        ],
      },
    ],
  },

  "readable-is-not-authentic": {
    category: "Authenticity",
    title: "A readable document is not yet a genuine document",
    description:
      "Reading a name, a date and a number answers one question. Knowing whether the card matches the edition it claims to be is another. Confusing the two lets a careful copy through.",
    takeaways: [
      "Reading extracts the fields. Visual authenticity compares the layout with a known edition.",
      "A fixed element, a logo or a label, is judged differently from a name or a date, which change from one card to the next.",
      "A conforming layout is not enough to approve: the document must still be valid, and the person present.",
    ],
    sections: [
      {
        id: "two-readings",
        title: "Two readings of the same photo",
        blocks: [
          {
            type: "p",
            text: "A photo of an identity document can be sharp, complete and perfectly readable. The name stands out, so does the expiry date, and the number leaves no doubt. It is tempting, then, to conclude that the document is good.",
          },
          {
            type: "p",
            text: "That conclusion comes too soon. Reading says what is written. It does not say whether what is written was printed on the right support, in the right place, with the elements that this edition always carries in the same place.",
          },
          {
            type: "highlight",
            text: "A copy can be readable. That is precisely what a copy is for.",
          },
        ],
      },
      {
        id: "layout",
        title: "What the layout tells you",
        blocks: [
          {
            type: "p",
            text: "Each edition of a document has a geometry. The title sits in one place, the portrait in another, and the printed labels do not move from one card to the next. Variable fields do change: the name, the date, the number. They are not compared with a model. What is checked is that they sit where the edition expects them.",
          },
          {
            type: "table",
            caption: "Two kinds of element, two checks",
            columns: ["Element", "What is checked", "Why"],
            rows: [
              [
                "Fixed element",
                "Its resemblance to the edition’s reference",
                "A logo, a title or a printed label should be the same on every card of that edition.",
              ],
              [
                "Variable field",
                "Its presence and its position",
                "The text changes from one person to the next. What must stay stable is where it is written.",
              ],
              [
                "Portrait area",
                "Its presence in the expected place",
                "A card with no portrait, or with a portrait out of place, does not have the edition’s layout.",
              ],
            ],
          },
          {
            type: "p",
            text: "Before that comparison, the card is straightened. A photo taken at an angle distorts distances. Until the four corners are brought flat, a shift may be nothing more than perspective.",
          },
        ],
      },
      {
        id: "known-edition",
        title: "You only judge what you know",
        blocks: [
          {
            type: "p",
            text: "The comparison assumes a reference edition: one side, one version, one template. Without that reference, the engine can still read the document. It cannot say that the document resembles a model it does not have.",
          },
          {
            type: "p",
            text: "That limit is useful. Inventing authenticity for an unknown edition would mean approving on an impression. A document whose front has no template therefore cannot be approved: the doubt is kept, not filled in.",
          },
          {
            type: "note",
            title: "The back follows the same rule, with one nuance",
            text: "The back is measured only if its template is loaded. A missing back template is not treated like an unknown front, because not every document has a back that is checked in the same way.",
          },
        ],
      },
      {
        id: "verdicts",
        title: "Pass, needs review, suspect",
        blocks: [
          {
            type: "p",
            text: "The authenticity check does not return a feeling. It returns a verdict, and that verdict affects the decision.",
          },
          {
            type: "steps",
            items: [
              {
                title: "Pass",
                text: "The layout matches the recognised edition. Authenticity can be counted as accepted. The other checks are still required.",
              },
              {
                title: "Needs review",
                text: "The card could not be aligned, or the gap is not clear enough to decide. If a retake is still possible, the photo is asked for again. Otherwise approval is blocked.",
              },
              {
                title: "Suspect",
                text: "The gap with the template is too large. Approval is blocked. An analyst cannot override it: a review does not replace an authenticity check.",
              },
            ],
          },
          {
            type: "p",
            text: "A failed alignment is not fraud. The photo was taken too close, too far, or against a background that blends into the card. While an attempt remains, the image is requested again rather than closing the file.",
          },
        ],
      },
      {
        id: "limits",
        title: "What the layout does not prove",
        blocks: [
          {
            type: "p",
            text: "A conforming layout says that the photo resembles the expected edition. It does not say that the holder is the person being filmed. Nor does it say, on its own, that the photographed object is a physical card rather than a screen or a photocopy. Presence and the face remain separate checks.",
          },
          {
            type: "p",
            text: "The score shown for a zone is not the decision either. The decision is made zone by zone, then summarised. A reassuring average can hide a fixed element that does not match.",
          },
          {
            type: "highlight",
            text: "Reading the document and recognising its edition are two proofs. Neither replaces the other.",
          },
        ],
      },
    ],
  },

  "the-device-behind-the-photo": {
    category: "Device risk",
    title: "The photo says nothing about the device",
    description:
      "A sharp image can come from a phone held in the hand, or from a program driving the browser. The device check happens before the first photo, and it cannot be read in the pixels.",
    takeaways: [
      "The device check starts after consent and before capture. Without it, no photo is accepted.",
      "An automated browser or a virtual camera stops the journey. Attempts that come too close together send the file to review.",
      "The IP address is not kept in clear text. The signal is used to count and to decide, not to build a file of addresses.",
    ],
    sections: [
      {
        id: "before-the-photo",
        title: "Before the first photo",
        blocks: [
          {
            type: "p",
            text: "A verification is often judged by its images: is the document sharp, is the face present? Those questions matter. They come, however, after a quieter one: where does the session that is about to take the photo come from?",
          },
          {
            type: "p",
            text: "After consent, the browser sends a reading. The person does not fill it in. The server draws a fingerprint from it, counts the attempts, and decides whether capture may begin. Until that check is recorded, the document upload is refused.",
          },
          {
            type: "highlight",
            text: "A flawless photo does not redeem a session that should never have started.",
          },
        ],
      },
      {
        id: "strong-signals",
        title: "Two signals that stop capture",
        blocks: [
          {
            type: "p",
            text: "Some gaps are not discussed at the moment of the photo. They close the journey before an image is taken.",
          },
          {
            type: "list",
            items: [
              "**The browser is driven by a program.** A human journey and an automated journey do not leave the same traces. If automation is established, capture is refused.",
              "**The camera is a virtual camera.** The name declared by the device is enough to recognise it. A virtual camera is the ordinary tool of a prepared video feed.",
            ],
          },
          {
            type: "p",
            text: "The message shown to the person names neither the fingerprint, nor the camera, nor the technical detail. They learn that the journey cannot continue, not how to get around it.",
          },
        ],
      },
      {
        id: "velocity",
        title: "Too many attempts, too quickly",
        blocks: [
          {
            type: "p",
            text: "An honest customer sometimes starts again: the photo is blurred, the glare returns, the link has expired. A fraudster starts again differently. They try, adjust, and try again, often from the same device or the same connection.",
          },
          {
            type: "p",
            text: "Velocity counts those retakes inside a time window. It looks at the device, the address, and the account when that account is known. Going over the limit does not necessarily stop the photo. It prevents automatic approval: the file goes to review, with the reason kept.",
          },
          {
            type: "table",
            caption: "Three counts, one idea",
            columns: ["What is counted", "What it signals"],
            rows: [
              ["The device", "The same phone or the same browser comes back too often."],
              ["The address", "Several journeys leave from the same connection in a short time."],
              ["The account", "The same reference strings attempts together."],
            ],
          },
          {
            type: "note",
            title: "A review signal is not a refusal",
            text: "Device review is recorded during the journey, but the review status is set only at the end. Setting it too early would prevent the photo and the face, and the analyst needs to see them.",
          },
        ],
      },
      {
        id: "what-is-kept",
        title: "What is kept, and what is not",
        blocks: [
          {
            type: "p",
            text: "The raw browser reading is not kept. The fingerprint is a digest: two identical readings give the same result, without keeping the original sheet. The IP address follows the same discipline. It is digested, never written in clear text in the file, the response or the audit trail.",
          },
          {
            type: "p",
            text: "That restraint has a cost, and it should be said. Some network checks, the country of connection, a VPN or a Tor node, are not yet decided by a provider. Until they are, they remain unavailable: they do not change the decision, and they must not be presented as checks that were done.",
          },
        ],
      },
      {
        id: "together",
        title: "The device completes the document; it does not replace it",
        blocks: [
          {
            type: "p",
            text: "An ordinary device does not prove that the document is genuine. A conforming document does not prove that the session is human. The two analyses meet only at the decision.",
          },
          {
            type: "p",
            text: "That is why a device review already recorded prevents approval, even if the document and the face agree. The analyst then sees the whole: the images, the fields, and the signal that prevented a conclusion on its own.",
          },
          {
            type: "highlight",
            text: "Device risk does not show on the photo. That is precisely why it has to be recorded elsewhere.",
          },
        ],
      },
    ],
  },

  "recognise-without-asking-again": {
    category: "Authentication",
    title: "Recognise a customer without asking for the document again",
    description:
      "Once identity has been verified, some operations only need to confirm that the same person is there. Asking for the passport again at every transfer tires the customer and does not answer the question any better.",
    takeaways: [
      "Biometric authentication answers a closed question: is this the person who was announced? It does not try to identify a stranger.",
      "A reference is born only from an approved identity verification. A face cannot be enrolled by hand.",
      "Consent, then presence, then comparison: the same order as the first verification.",
    ],
    sections: [
      {
        id: "another-question",
        title: "A different question from the first time",
        blocks: [
          {
            type: "p",
            text: "Identity verification establishes who the person is. It reads a document, confirms presence, compares a face. That is the right tool for entering a relationship. It is not always the right tool for what comes after.",
          },
          {
            type: "p",
            text: "Before a transfer, a change of contact details or a recovery of access, you already know who should be acting. The question is no longer “who is this?”. It is “is this that person, now?”.",
          },
          {
            type: "highlight",
            text: "Asking for the document again answers a question you have already settled.",
          },
        ],
      },
      {
        id: "enrolment",
        title: "The reference comes from a verified identity",
        blocks: [
          {
            type: "p",
            text: "Authentication compares the face that is present with a reference already enrolled. That reference is not created in a form. It is born after an identity verification approved in production, when enrolment is enabled and your customer reference has been sent.",
          },
          {
            type: "p",
            text: "Without an active enrolment, no session is opened. A face cannot be added by hand. Every reference therefore traces back to an identity file, not to a photo deposited without a check.",
          },
          {
            type: "note",
            title: "Two separate things",
            text: "Deleting the identity file does not revoke the facial reference. To remove that reference, the enrolment itself must be revoked.",
          },
        ],
      },
      {
        id: "closed-question",
        title: "Compare, without identifying",
        blocks: [
          {
            type: "p",
            text: "The session does not search a database to find whose face this is. It receives an announced person, finds their reference, and answers yes or no, with the reasons.",
          },
          {
            type: "p",
            text: "That limit is a protection. A system that looked for the closest face in a whole population would be doing something else: identification. Here the question stays closed. If the reference does not exist, there is nothing to compare.",
          },
          {
            type: "list",
            items: [
              "**Confirming a sensitive operation.** A transfer or a payment is authorised only if the face matches the reference.",
              "**Changing contact details.** A new email, a new phone number or a new payee asks for the same confirmation.",
              "**Recovering access.** A forgotten password or a locked account can be reopened by the face, without asking for the document again.",
              "**A new device.** An unusual sign-in asks for proof of presence, not only for a secret.",
            ],
          },
        ],
      },
      {
        id: "same-order",
        title: "The same order as the first time",
        blocks: [
          {
            type: "p",
            text: "The journey has few steps, and their order does not change. Your system opens the session. The person receives a link valid for one hour and opens it on their phone. They accept the processing of their face before the camera opens. Presence is confirmed. Only then is the face compared with the reference.",
          },
          {
            type: "p",
            text: "If the person refuses, the session closes without capture. Consent has value only if refusal is possible. Plan another path then: your support team, or a visit to a branch.",
          },
          {
            type: "p",
            text: "The image taken during the session is deleted at the end. The comparison relies on a technical representation of the enrolled face. The image from the original verification stays in the identity file; it is not read again during authentication.",
          },
        ],
      },
      {
        id: "not-a-substitute",
        title: "This is not a second identity verification",
        blocks: [
          {
            type: "p",
            text: "Authentication does not read the document again, does not recheck the expiry date, and does not replace screening. It assumes those checks have already happened, or that they happen elsewhere, at the moment that belongs to them.",
          },
          {
            type: "p",
            text: "It also has no sandbox. A reference is born from an identity that was actually verified: the service runs on a production integration.",
          },
          {
            type: "highlight",
            text: "The first verification says who the person is. The ones that follow only say that they have come back.",
          },
        ],
      },
    ],
  },

  "the-portrait-on-the-document": {
    category: "Biometrics",
    title: "The portrait on the document asks a closed question",
    description:
      "The presence check says that a person is there. The comparison says whether that face resembles the one printed on the document. That degree of resemblance replaces neither the reading of the document nor the judgement of its authenticity.",
    takeaways: [
      "The comparison starts only after presence has been confirmed, and it uses the image kept by that check.",
      "A degree of resemblance is not a yes. Below one threshold the file is refused. Between two thresholds it goes to review.",
      "A matching face does not approve a document already sent to review, and it does not make a false document genuine.",
    ],
    sections: [
      {
        id: "closed-question",
        title: "Two images, one question",
        blocks: [
          {
            type: "p",
            text: "Once the document has been read and presence confirmed, one narrow question remains: does the face of the person who is present resemble the portrait printed on this document? The comparison does not look up a name in a database. Nor does it say that the document is genuine. It measures a resemblance between two images.",
          },
          {
            type: "p",
            text: "The face image is not a photo chosen afterwards from a gallery. It is the image kept by the presence check. If that check fails, the comparison does not take place. Comparing first, and checking presence afterwards, would mean scoring the resemblance of an image whose origin is still unknown.",
          },
          {
            type: "highlight",
            text: "Presence says that someone is there. The portrait only says whom that someone must resemble.",
          },
        ],
      },
      {
        id: "printed-portrait",
        title: "A printed portrait is not a selfie",
        blocks: [
          {
            type: "p",
            text: "The portrait on a document is often several years old. It is small, sometimes poorly lit, sometimes crossed by a reflection or a hologram. The person may have changed glasses, beard or hairstyle. A serious comparison has to accept some of that gap, without turning every difference into fraud.",
          },
          {
            type: "p",
            text: "The reverse is equally true. A strong resemblance can come from a lookalike, a brother or a sister, or a portrait already forged on the card. The score says that two faces resemble each other. It does not say that the card was issued to the person who is present.",
          },
          {
            type: "list",
            items: [
              "**Time.** A passport may have been issued years earlier. The face has changed; the portrait has not.",
              "**The capture.** A reflection on the portrait, a document photo that is too dark, a cropped face: resemblance falls without there being an impostor.",
              "**No face to compare.** If no comparable face is found on the document, there is no match to keep.",
            ],
          },
        ],
      },
      {
        id: "score",
        title: "A number, then a decision",
        blocks: [
          {
            type: "p",
            text: "The comparison returns a degree of resemblance. That number is not a probability that the person is the one on the document. It is not a certainty percentage. It only places the file on one side or the other of a rule written in advance.",
          },
          {
            type: "steps",
            items: [
              {
                title: "Below the refusal threshold",
                text: "The resemblance is too weak. The file is refused, with the mismatch reason. A human review cannot turn that refusal into an approval: the proof of a match is missing.",
              },
              {
                title: "Between the two thresholds",
                text: "The resemblance is uncertain. The file goes to review. An analyst looks at the portrait and the face, then confirms or not. This is the zone where age, light and the printing of the portrait call for a human look.",
              },
              {
                title: "Above the approval threshold",
                text: "The resemblance is enough for this rule. Presence has already been confirmed. The face can then contribute to approval, if the document itself does not call for a review.",
              },
            ],
          },
          {
            type: "note",
            title: "An organisation can tighten, not loosen",
            text: "The default thresholds can be raised. They cannot be lowered below the platform floor. A stricter policy sends more files to refusal or review. It cannot accept a resemblance that the floor refuses.",
          },
        ],
      },
      {
        id: "review-stays",
        title: "The face does not correct the document",
        blocks: [
          {
            type: "p",
            text: "If the reading of the document has already concluded a refusal, the journey stops before the face. If it has concluded a review, a matching face does not turn that review into an approval. The document reasons stay on the file, beside those of the face.",
          },
          {
            type: "p",
            text: "That separation avoids a frequent confusion. A person can perfectly resemble the portrait on an expired card, a card outside the accepted list, or a card whose machine-readable zone contradicts the printed name. The resemblance then answers its own question, and the document answers its own. The two answers stay distinct.",
          },
          {
            type: "highlight",
            text: "A matching face on a doubtful document leaves a doubtful file.",
          },
        ],
      },
      {
        id: "limits",
        title: "What the comparison does not close",
        blocks: [
          {
            type: "p",
            text: "The comparison does not read the expiry date again, does not recalculate the machine-readable zone, and does not judge the layout. Nor does it replace screening: resembling the portrait says nothing about sanctions lists or politically exposed persons.",
          },
          {
            type: "p",
            text: "It is not used either to recognise a customer who has already been verified. That other question, confirming that a person has come back without asking for the document again, belongs to biometric authentication, and it relies on a reference enrolled after a first approved verification.",
          },
          {
            type: "p",
            text: "For the file, the useful result is therefore not the number alone. It is the decision, with its reason: match, uncertain resemblance, or mismatch. Support, an analyst and a later audit can then reread what was concluded, without having to reinvent the meaning of the score.",
          },
        ],
      },
    ],
  },
};
