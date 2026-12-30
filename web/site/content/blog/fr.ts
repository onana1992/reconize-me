import type { BlogContent } from "../../lib/blog";

/*
 * Articles du blog, en français.
 *
 * Trois règles d'écriture, les mêmes que pour le reste du site :
 *
 *   - aucun chiffre que nous ne pouvons pas montrer, aucun client cité,
 *     aucun témoignage (CDC §8.3) ;
 *   - ce qui est dit du produit décrit un comportement réel de l'API ;
 *   - tout exemple de pièce est un spécimen fabriqué, jamais une pièce réelle.
 */

export const posts: BlogContent = {
  "decisions-with-reasons": {
    category: "Décision",
    title: "Une décision sans motif n’est qu’un verdict",
    description:
      "Approuver ou refuser ne suffit pas. Ce qui rend une vérification d’identité utile, c’est ce qu’elle laisse au dossier : des raisons lisibles, stables et vérifiables.",
    takeaways: [
      "Un score seul ne s’explique ni à un client, ni à un analyste, ni à un contrôleur.",
      "Une photo floue et une pièce falsifiée ne sont pas le même événement : elles ne doivent pas produire la même réponse.",
      "Un motif utile est court, stable, sans donnée personnelle, et rattaché à la version des règles qui l’ont produit.",
    ],
    sections: [
      {
        id: "score",
        title: "Le score, ce faux ami",
        blocks: [
          {
            type: "p",
            text: "Beaucoup de systèmes de vérification rendent un nombre : une valeur entre zéro et un, ou une note sur cent. Le nombre rassure, parce qu’il ressemble à une mesure. Mais il ne répond à aucune des questions qu’on vous posera ensuite.",
          },
          {
            type: "p",
            text: "Le client refusé demande ce qu’il doit corriger. L’analyste qui reprend le dossier demande où regarder. Le contrôleur, deux ans plus tard, demande pourquoi cette personne est entrée en relation avec vous. À ces trois questions, un score répond la même chose : rien.",
          },
          {
            type: "highlight",
            text: "Un score dit à quel point la machine est sûre d’elle. Il ne dit pas de quoi.",
          },
        ],
      },
      {
        id: "readers",
        title: "Trois lecteurs, trois besoins",
        blocks: [
          {
            type: "p",
            text: "Une décision d’identité est lue par au moins trois personnes, à trois moments différents.",
          },
          {
            type: "steps",
            items: [
              {
                title: "Le support, tout de suite",
                text: "Il doit pouvoir dire au client quoi faire : reprendre la photo, présenter une pièce en cours de validité, utiliser un autre document. Sans motif, il ne peut que conseiller de réessayer.",
              },
              {
                title: "L’analyste, dans l’heure",
                text: "Un dossier placé en revue sans explication oblige à tout revérifier. Avec le motif, l’analyste va droit à l’écart : une comparaison de visage limite, une bande de lecture optique partielle, un champ obligatoire manquant.",
              },
              {
                title: "Le contrôle, bien plus tard",
                text: "La question n’est plus de savoir si la décision était bonne, mais si vous pouvez montrer comment elle a été prise. Le dossier doit parler seul, sans la mémoire de ceux qui l’ont traité.",
              },
            ],
          },
        ],
      },
      {
        id: "events",
        title: "Une photo floue n’est pas une fraude",
        blocks: [
          {
            type: "p",
            text: "La confusion la plus coûteuse consiste à ranger tous les échecs dans la même case. Une image illisible, une pièce périmée et un visage qui ne correspond pas sont trois événements différents. Ils appellent trois réponses différentes.",
          },
          {
            type: "table",
            caption: "Quatre situations, quatre réponses",
            columns: ["Ce qui s’est passé", "La bonne réponse", "Pourquoi"],
            rows: [
              [
                "La photo est floue, coupée ou couverte d’un reflet",
                "Demander une nouvelle prise, sur place",
                "Il n’y a encore rien à juger. La personne est là, autant en profiter.",
              ],
              [
                "La pièce est expirée ou n’est pas prise en charge",
                "Refuser, avec le motif",
                "Le contrôle est déterministe. Aucune revue humaine ne rendra la pièce valide.",
              ],
              [
                "La ressemblance est incertaine, une lecture est incomplète",
                "Confier le dossier à un analyste",
                "Le doute est légitime. C’est précisément le cas où un regard humain apporte quelque chose.",
              ],
              [
                "Tous les contrôles concordent",
                "Approuver",
                "Et conserver les motifs quand même : une approbation se justifie autant qu’un refus.",
              ],
            ],
          },
          {
            type: "p",
            text: "Traiter une photo ratée comme une tentative de fraude a deux effets. Vous perdez un client honnête, et vos statistiques de fraude deviennent inutilisables, puisqu’elles mélangent des tremblements de main et des faux documents.",
          },
        ],
      },
      {
        id: "good-reason",
        title: "À quoi ressemble un bon motif",
        blocks: [
          {
            type: "p",
            text: "Un motif n’est pas une phrase rédigée pour l’occasion. C’est un code court, choisi dans une liste connue. Quatre propriétés le rendent exploitable.",
          },
          {
            type: "list",
            items: [
              "**Il est stable.** Le même écart produit toujours le même code, ce qui permet de compter, de comparer et d’automatiser la suite.",
              "**Il ne contient aucune donnée personnelle.** Il peut donc être journalisé, montré au support et transmis dans une notification sans précaution particulière.",
              "**Il désigne un contrôle, pas une impression.** Pièce expirée, bande de lecture incohérente, présence non confirmée : chaque motif renvoie à une vérification précise, que l’on peut refaire.",
              "**Il est daté par ses règles.** Les seuils évoluent. Conserver la version des règles appliquées permet d’expliquer une décision ancienne avec les critères de l’époque, pas avec ceux d’aujourd’hui.",
            ],
          },
          {
            type: "p",
            text: "Cette dernière propriété est la plus souvent oubliée. Un seuil de ressemblance ajusté en mars ne doit pas rendre incompréhensibles les dossiers de janvier.",
          },
        ],
      },
      {
        id: "human-review",
        title: "La revue humaine a aussi besoin de limites",
        blocks: [
          {
            type: "p",
            text: "Donner le dernier mot à un analyste est sain, à condition de préciser sur quoi. Une ressemblance limite se discute : deux personnes raisonnables peuvent regarder les deux portraits et trancher. Une pièce expirée ne se discute pas.",
          },
          {
            type: "p",
            text: "Un système sérieux distingue donc les doutes qu’une revue peut lever et les preuves qu’elle ne peut pas remplacer. Si un analyste pouvait approuver un dossier dont la pièce est périmée, la revue ne serait plus un contrôle, mais une porte dérobée. Et chaque intervention humaine doit laisser la même trace qu’une décision automatique : qui, quand, et pour quel motif.",
          },
        ],
      },
      {
        id: "questions",
        title: "Cinq questions à poser à un fournisseur",
        blocks: [
          {
            type: "p",
            text: "Avant de choisir une solution de vérification, demandez une démonstration sur un dossier refusé plutôt que sur un dossier approuvé. Puis posez ces questions.",
          },
          {
            type: "list",
            ordered: true,
            items: [
              "Que reçoit mon système quand une vérification échoue : un score, ou une issue accompagnée de ses motifs ?",
              "Une photo inexploitable est-elle reprise pendant le parcours, ou comptée comme un refus ?",
              "La liste des motifs est-elle documentée et versionnée ?",
              "Puis-je retrouver, pour un dossier ancien, la version des règles qui s’appliquait ?",
              "Qu’est-ce qu’un analyste a le droit d’approuver, et qu’est-ce qui lui est interdit ?",
            ],
          },
          {
            type: "p",
            text: "Les réponses en disent plus long sur un produit que n’importe quel taux de précision affiché en page d’accueil.",
          },
        ],
      },
    ],
  },

  "reading-the-mrz": {
    category: "Lecture des pièces",
    title: "La bande de lecture optique ne prouve pas l’authenticité",
    description:
      "La bande de lecture optique tient en quelques dizaines de caractères et un calcul d’école primaire. Voici comment elle fonctionne, ce qu’elle prouve, et ce qu’elle ne prouvera jamais.",
    takeaways: [
      "La bande de lecture optique répète les données de la pièce dans un format que toute machine sait lire, avec des chiffres de contrôle.",
      "Ces chiffres détectent une erreur de lecture ou une retouche maladroite. Ils ne prouvent pas que la pièce est authentique : leur calcul est public.",
      "Le nom de la bande et le nom imprimé diffèrent souvent de façon légitime. Les comparer demande de la tolérance, pas une égalité stricte.",
    ],
    sections: [
      {
        id: "written-twice",
        title: "Une pièce écrite deux fois",
        blocks: [
          {
            type: "p",
            text: "Regardez le bas de la page d’identité d’un passeport. Deux lignes de capitales, de chiffres et de chevrons, dans une police raide qui semble venir d’une autre époque. C’est la bande de lecture optique, que les spécialistes appellent MRZ, pour machine readable zone.",
          },
          {
            type: "p",
            text: "Elle date d’un temps où les machines lisaient mal. Sa police et son alphabet réduit ont été choisis pour qu’un lecteur optique rudimentaire ne confonde pas les caractères. Son format est fixé par une norme internationale, le document 9303 de l’Organisation de l’aviation civile internationale, et il est le même quel que soit le pays émetteur.",
          },
          {
            type: "p",
            text: "L’idée est simple : la pièce est écrite deux fois. Une fois pour les humains, avec des libellés, des accents et une mise en page propre à chaque pays. Une fois pour les machines, toujours au même endroit et dans le même ordre.",
          },
        ],
      },
      {
        id: "formats",
        title: "Trois formats, un seul alphabet",
        blocks: [
          {
            type: "p",
            text: "La norme prévoit trois gabarits, selon la taille du document.",
          },
          {
            type: "table",
            caption: "Les trois formats de bande de lecture optique",
            columns: ["Format", "Documents", "Bande"],
            rows: [
              ["TD3", "Passeports", "2 lignes de 44 caractères"],
              ["TD1", "Cartes au format carte bancaire", "3 lignes de 30 caractères"],
              ["TD2", "Cartes et titres de format intermédiaire", "2 lignes de 36 caractères"],
            ],
          },
          {
            type: "p",
            text: "L’alphabet, lui, ne change pas : les vingt-six capitales sans accent, les dix chiffres, et le chevron `<`, qui sert à la fois d’espace et de remplissage. Rien d’autre. Pas de minuscule, pas de tiret, pas d’apostrophe.",
          },
          {
            type: "specimen",
            label: "Spécimen fictif · format TD3",
            lines: [
              "P<UTOSPECIMEN<<MARIE<CLAIRE<<<<<<<<<<<<<<<<<",
              "SP00000012UTO8507147F3001019<<<<<<<<<<<<<<02",
            ],
            caption:
              "Première ligne : type de document, État émetteur, nom, puis prénoms après deux chevrons. Seconde ligne : numéro de la pièce, nationalité, date de naissance, sexe, date d’expiration et champ facultatif. Cette pièce n’existe pas : UTO désigne Utopia, le pays imaginaire des exemples de la norme.",
          },
        ],
      },
      {
        id: "check-digit",
        title: "Le chiffre de contrôle, un calcul d’école primaire",
        blocks: [
          {
            type: "p",
            text: "Plusieurs champs de la bande sont suivis d’un chiffre supplémentaire : le numéro de la pièce, la date de naissance, la date d’expiration. Ce chiffre se calcule à partir du champ qu’il suit, en trois temps.",
          },
          {
            type: "list",
            ordered: true,
            items: [
              "Chaque caractère reçoit une valeur. Un chiffre vaut lui-même, les lettres valent de 10 pour A à 35 pour Z, et le chevron vaut 0.",
              "Chaque valeur est multipliée par un poids. Les poids se répètent dans l’ordre 7, 3, 1.",
              "On additionne les produits. Le chiffre de contrôle est le reste de la division de cette somme par 10.",
            ],
          },
          {
            type: "p",
            text: "Prenons la date de naissance du spécimen, le 14 juillet 1985. La bande l’écrit `850714`.",
          },
          {
            type: "table",
            dense: true,
            caption: "Calcul du chiffre de contrôle de 850714",
            columns: ["Caractère", "Valeur", "Poids", "Produit"],
            rows: [
              ["8", "8", "7", "56"],
              ["5", "5", "3", "15"],
              ["0", "0", "1", "0"],
              ["7", "7", "7", "49"],
              ["1", "1", "3", "3"],
              ["4", "4", "1", "4"],
              ["Somme", "", "", "127"],
            ],
          },
          {
            type: "p",
            text: "127 divisé par 10 laisse un reste de 7. La bande porte donc `8507147`, comme sur le spécimen. Si un lecteur confond le 1 avec un 7, ou si quelqu’un retouche l’année, la somme change et le chiffre ne tombe plus juste.",
          },
          {
            type: "p",
            text: "Sur un passeport, un dernier chiffre reprend le même calcul sur l’ensemble des champs protégés de la seconde ligne. Modifier un champ oblige donc à recalculer deux chiffres, pas un.",
          },
        ],
      },
      {
        id: "proof",
        title: "Ce que la bande prouve, et ce qu’elle ne prouve pas",
        blocks: [
          {
            type: "p",
            text: "Le chiffre de contrôle a été conçu pour attraper les erreurs de lecture, et il le fait très bien. Il attrape aussi, par ricochet, les falsifications paresseuses : celui qui gratte une date sans toucher à la bande se trahit.",
          },
          {
            type: "p",
            text: "Mais le calcul est public, et il tient sur un coin de table. Un faussaire appliqué recalcule les chiffres en quelques minutes. Une bande dont tous les contrôles tombent juste prouve une seule chose : elle est cohérente avec elle-même.",
          },
          {
            type: "highlight",
            text: "Une bande valide ne dit pas que la pièce est vraie. Une bande invalide dit presque toujours que quelque chose ne va pas.",
          },
          {
            type: "p",
            text: "Sa vraie valeur apparaît quand on la rapproche du reste. La date de naissance de la bande est-elle celle qui est imprimée plus haut ? Le numéro est-il le même ? Le nom correspond-il ? Une pièce raconte la même histoire à deux endroits : un écart entre les deux versions est un signal bien plus parlant qu’un chiffre de contrôle isolé.",
          },
          {
            type: "note",
            title: "Une limite à connaître",
            text: "Sur un passeport, le nom figure sur la première ligne, qui ne porte aucun chiffre de contrôle. Le chiffre final ne couvre que des champs de la seconde ligne. Un nom altéré dans la bande ne se détecte donc que par comparaison avec le nom imprimé.",
          },
        ],
      },
      {
        id: "names",
        title: "Le casse-tête des noms",
        blocks: [
          {
            type: "p",
            text: "Comparer deux dates est facile. Comparer deux noms l’est beaucoup moins, parce que la bande ne peut pas écrire un nom tel qu’il est.",
          },
          {
            type: "list",
            items: [
              "**Les accents disparaissent.** É devient E, et certaines lettres sont transcrites en deux caractères : Ü peut devenir UE, Ø peut devenir OE.",
              "**Les tirets et les apostrophes n’existent pas.** Un nom composé s’écrit avec un chevron à la place du tiret.",
              "**La place est comptée.** Sur un passeport, le nom et les prénoms se partagent 39 caractères. Un nom long est tronqué, et les derniers prénoms disparaissent parfois entièrement.",
              "**L’ordre est imposé.** Le nom vient d’abord, puis deux chevrons, puis les prénoms, quel que soit l’usage du pays émetteur.",
            ],
          },
          {
            type: "p",
            text: "La conséquence est contre-intuitive : une différence entre le nom imprimé et le nom de la bande est souvent parfaitement normale. Exiger une égalité stricte, caractère pour caractère, revient à refuser des personnes dont le seul tort est de porter trois prénoms.",
          },
          {
            type: "p",
            text: "Une comparaison correcte normalise d’abord les deux versions, puis accepte que la bande soit une forme abrégée du nom imprimé. Elle refuse en revanche qu’elle dise autre chose. Un nom tronqué est un début de nom, pas un autre nom.",
          },
        ],
      },
      {
        id: "failures",
        title: "Illisible, incohérente, contradictoire : trois échecs distincts",
        blocks: [
          {
            type: "p",
            text: "Quand la bande pose problème, tout dépend de la nature du problème.",
          },
          {
            type: "steps",
            items: [
              {
                title: "La bande est illisible",
                text: "Un doigt la recouvre, un reflet la traverse, la photo est coupée trop haut. C’est d’abord un problème de prise de vue, pas un indice de fraude. Mais tant que la bande n’a pas été lue, la pièce n’a pas été contrôlée, et le dossier ne peut pas être approuvé en l’état.",
              },
              {
                title: "Les chiffres de contrôle ne tombent pas juste",
                text: "Soit la lecture s’est trompée sur un caractère, soit la bande a été modifiée. Dans les deux cas, ses données ne sont pas fiables et ne doivent pas servir de référence.",
              },
              {
                title: "La bande contredit la zone imprimée",
                text: "Les deux se lisent bien, mais ne racontent pas la même histoire. C’est le cas le plus sérieux, et celui qui mérite d’être signalé explicitement à la personne qui reprendra le dossier.",
              },
            ],
          },
          {
            type: "p",
            text: "Ranger ces trois situations sous un même message d’erreur prive l’analyste de l’information dont il a besoin. Les nommer séparément lui dit où regarder.",
          },
        ],
      },
    ],
  },

  "liveness-beyond-the-selfie": {
    category: "Biométrie",
    title: "Un selfie ne prouve pas une présence",
    description:
      "Comparer deux visages répond à une question. Savoir si une personne se trouve réellement devant la caméra en est une autre. Les confondre est l’erreur la plus répandue de la vérification à distance.",
    takeaways: [
      "La comparaison de visages dit que deux images se ressemblent. Elle ne dit pas d’où vient la seconde.",
      "Une attaque peut viser la caméra, avec une photo ou un écran, ou la contourner, avec un flux vidéo injecté.",
      "La présence se vérifie avant la comparaison, et une ressemblance incertaine se confie à un humain plutôt qu’à un seuil.",
    ],
    sections: [
      {
        id: "two-questions",
        title: "Deux questions que l’on confond",
        blocks: [
          {
            type: "p",
            text: "Une vérification d’identité à distance pose deux questions au visage. La première : ce visage est-il celui du portrait imprimé sur la pièce ? La seconde : ce visage appartient-il à une personne qui se trouve là, maintenant, devant l’appareil ?",
          },
          {
            type: "p",
            text: "La comparaison répond à la première. Elle prend deux images et mesure leur ressemblance. Elle ne sait rien de la façon dont la seconde image a été produite. Une photo de profil récupérée en ligne ressemble parfaitement à son propriétaire.",
          },
          {
            type: "highlight",
            text: "La ressemblance est une propriété de l’image. La présence est une propriété du moment.",
          },
          {
            type: "p",
            text: "Tant que la seconde question n’a pas reçu de réponse, la première n’a aucune valeur. Un système qui compare sans vérifier la présence confirme seulement que le fraudeur possède une bonne photo de sa victime.",
          },
        ],
      },
      {
        id: "attacks",
        title: "Deux familles d’attaques",
        blocks: [
          {
            type: "p",
            text: "Les tentatives de tromper un contrôle de visage se rangent en deux familles, qui n’appellent pas les mêmes défenses.",
          },
          {
            type: "steps",
            items: [
              {
                title: "Montrer autre chose à la caméra",
                text: "Un portrait imprimé, une photo affichée sur un second téléphone, une vidéo rejouée sur une tablette, un masque. La caméra fonctionne normalement, mais ce qu’elle filme n’est pas une personne. Les spécialistes parlent d’attaque par présentation.",
              },
              {
                title: "Remplacer la caméra",
                text: "Ici, rien n’est présenté à l’objectif. Un logiciel se fait passer pour la caméra et fournit un flux préparé à l’avance, ou fabriqué à la volée. C’est l’attaque par injection, et elle se combat ailleurs : du côté de l’appareil et de la session, pas seulement de l’image.",
              },
            ],
          },
          {
            type: "p",
            text: "La distinction compte, parce qu’une défense excellente contre la première famille peut être aveugle à la seconde. Une image injectée n’a ni reflet d’écran ni bord de papier. Du point de vue des pixels, elle est irréprochable.",
          },
        ],
      },
      {
        id: "signals",
        title: "Ce qu’observe un contrôle de présence",
        blocks: [
          {
            type: "p",
            text: "Un contrôle de présence cherche les indices qu’une scène réelle produit et qu’une reproduction peine à imiter : le relief d’un visage, la façon dont la lumière s’y pose, la cohérence du mouvement d’une image à l’autre. Certains contrôles demandent un geste à la personne. D’autres travaillent sans rien demander, à partir d’une courte séquence.",
          },
          {
            type: "p",
            text: "Aucune de ces méthodes n’est infaillible. C’est la raison pour laquelle un contrôle sérieux s’appuie aussi sur ce qui entoure l’image.",
          },
          {
            type: "list",
            items: [
              "**Le navigateur est-il piloté par un programme ?** Un parcours humain et un parcours automatisé ne laissent pas les mêmes traces.",
              "**La caméra est-elle une vraie caméra ?** Une caméra virtuelle est l’outil de base de l’injection.",
              "**Combien de tentatives ce même appareil a-t-il déjà faites ?** Un fraudeur essaie, ajuste et recommence. Un client honnête ne s’acharne pas.",
            ],
          },
          {
            type: "p",
            text: "Pris un par un, ces signaux ne prouvent rien. Réunis avec l’analyse de l’image, ils dessinent un contexte.",
          },
        ],
      },
      {
        id: "order",
        title: "L’ordre des contrôles n’est pas un détail",
        blocks: [
          {
            type: "p",
            text: "La présence se vérifie d’abord. La comparaison vient ensuite, et elle doit porter sur le visage dont la présence vient d’être établie. Comparer une image pendant qu’une autre sert à prouver la présence ouvre une brèche : rien ne garantit plus que le visage comparé est celui de la personne présente.",
          },
          {
            type: "p",
            text: "La même logique vaut pour le consentement. L’image d’un visage est une donnée biométrique, parmi les plus sensibles qui soient. La personne doit savoir ce qui va être fait, et l’accepter, avant que la caméra ne s’ouvre. Si elle refuse, rien ne doit être capturé.",
          },
        ],
      },
      {
        id: "threshold",
        title: "Le seuil, ce compromis que personne n’aime expliquer",
        blocks: [
          {
            type: "p",
            text: "Une comparaison de visages ne rend pas un oui ou un non. Elle rend un degré de ressemblance, et quelqu’un doit décider à partir de quel niveau on l’accepte. Placer la barre haut écarte davantage d’imposteurs et refuse davantage de clients légitimes : ceux qui ont vieilli depuis la délivrance de leur pièce, changé de lunettes, ou dont le portrait est simplement mal imprimé. La placer bas fait l’inverse.",
          },
          {
            type: "p",
            text: "Il n’existe pas de réglage qui supprime les deux erreurs à la fois. Méfiez-vous donc d’un taux de précision unique : il ne dit ni sur quelle population il a été mesuré, ni laquelle des deux erreurs a été privilégiée.",
          },
          {
            type: "p",
            text: "La réponse la plus honnête consiste à ne pas forcer la décision. Au-dessus d’un seuil, le dossier passe. En dessous d’un autre, il est refusé. Entre les deux s’étend une zone grise, et cette zone appartient à un être humain, qui regarde les deux portraits et tranche.",
          },
          {
            type: "note",
            title: "Un mot sur les normes",
            text: "La norme ISO/IEC 30107 fournit le vocabulaire et la méthode pour évaluer la détection des attaques par présentation. Elle est utile pour comparer des solutions, à condition de demander le rapport d’essai lui-même, et non une simple mention de conformité.",
          },
        ],
      },
      {
        id: "after",
        title: "Et après la première vérification ?",
        blocks: [
          {
            type: "p",
            text: "Une fois qu’une personne a été vérifiée avec sa pièce, son visage peut servir de référence pour la suite. Avant un virement important, un changement de coordonnées ou une reprise d’accès, il suffit de confirmer que la personne présente est bien celle qui a été vérifiée. Aucune pièce n’est redemandée.",
          },
          {
            type: "p",
            text: "Les mêmes règles s’appliquent alors, dans le même ordre : le consentement, la présence, puis la comparaison. La seule différence est l’image de référence. Ce n’est plus un portrait imprimé sur un document, mais un visage déjà reconnu comme réel.",
          },
        ],
      },
    ],
  },

  "capture-quality-and-drop-off": {
    category: "Parcours client",
    title: "Une vérification se gagne ou se perd à la prise de vue",
    description:
      "Avant d’être un problème de fraude, l’ouverture de compte à distance est un problème de photographie. Sept principes pour qu’un client honnête arrive au bout du parcours.",
    takeaways: [
      "Un client qui abandonne n’est pas un fraudeur écarté : c’est un client perdu, et il ne figure dans aucun rapport de fraude.",
      "La qualité de l’image se contrôle pendant la capture, tant que la personne tient encore sa pièce en main.",
      "Un message utile dit ce qui ne va pas et comment le corriger, dans la langue de la personne.",
    ],
    sections: [
      {
        id: "photography",
        title: "Un problème de photographie",
        blocks: [
          {
            type: "p",
            text: "On demande à quelqu’un de photographier un petit rectangle brillant, couvert d’un film réfléchissant, avec un téléphone tenu d’une main, souvent le soir, sous un plafonnier. Puis on s’étonne que l’image soit floue.",
          },
          {
            type: "p",
            text: "La personne n’est pas en cause. Une pièce d’identité est un objet difficile à photographier : ses éléments de sécurité sont précisément conçus pour réagir à la lumière. Un parcours de vérification qui ignore cette réalité traite ses clients comme des suspects dès la première photo ratée.",
          },
          {
            type: "highlight",
            text: "Chaque reprise de photo évitable est une occasion donnée au client de fermer l’onglet.",
          },
        ],
      },
      {
        id: "silent-cost",
        title: "Le coût qui n’apparaît nulle part",
        blocks: [
          {
            type: "p",
            text: "Un refus laisse une trace. Un abandon n’en laisse aucune : la personne ferme la page, et le dossier reste ouvert jusqu’à son expiration. Aucune alerte, aucun motif, aucune ligne dans le rapport mensuel.",
          },
          {
            type: "p",
            text: "C’est ce qui rend l’abandon dangereux. Une équipe qui ne suit que ses approbations et ses refus peut croire son parcours excellent, alors qu’une partie de ses clients n’arrive jamais jusqu’à la décision.",
          },
        ],
      },
      {
        id: "principles",
        title: "Sept principes pour un parcours qui aboutit",
        blocks: [
          {
            type: "steps",
            items: [
              {
                title: "Ne rien faire installer",
                text: "Un lien qui s’ouvre dans le navigateur du téléphone suffit. Chaque étape ajoutée avant la première photo, un téléchargement ou une création de compte, est une raison de plus de renoncer.",
              },
              {
                title: "Expliquer avant de demander",
                text: "Dire ce qui va être photographié, pourquoi, et ce qu’il en sera fait. Le consentement n’est pas une formalité à expédier : c’est le moment où la personne décide de vous faire confiance.",
              },
              {
                title: "Contrôler l’image tout de suite",
                text: "Netteté, reflets, cadrage : ces défauts se détectent dès la capture. Les signaler trois minutes plus tard, ou le lendemain par courriel, c’est demander à la personne de tout recommencer.",
              },
              {
                title: "Dire ce qui ne va pas",
                text: "« Photo refusée » n’aide personne. « Un reflet masque la date d’expiration, inclinez légèrement la pièce » permet de réussir la prise suivante.",
              },
              {
                title: "Ne pas punir l’erreur honnête",
                text: "Une photo floue n’est pas une tentative de fraude et ne doit pas être comptée comme telle. La confondre avec un signal de risque fausse à la fois l’expérience et les statistiques.",
              },
              {
                title: "Parler la langue de la personne",
                text: "Le parcours suit la langue du navigateur, sans écran de choix préalable. Une consigne mal comprise produit une mauvaise photo.",
              },
              {
                title: "Annoncer ce qui reste",
                text: "La pièce, puis le visage, puis le résultat. Quelqu’un qui sait qu’il reste deux étapes les termine plus volontiers que quelqu’un qui ignore où il va.",
              },
            ],
          },
        ],
      },
      {
        id: "retake",
        title: "Reprise n’est pas refus",
        blocks: [
          {
            type: "p",
            text: "La distinction la plus utile d’un parcours de vérification tient en une phrase : une image inexploitable n’est pas une décision. Tant que la pièce n’a pas pu être lue, il n’y a rien à approuver ni à refuser. Il y a seulement une photo à refaire.",
          },
          {
            type: "p",
            text: "Cela suppose que le système sache faire la différence entre ce qu’il ne voit pas et ce qu’il voit et n’accepte pas. Une date d’expiration masquée par un reflet appelle une nouvelle prise. Une date d’expiration lisible et dépassée appelle un refus. Les deux situations se ressemblent dans un tableau de bord. Elles n’ont rien de commun pour la personne concernée.",
          },
          {
            type: "p",
            text: "Il faut aussi une limite. Un nombre de reprises illimité offre un terrain d’essai à qui cherche la photo qui passera. Un plafond raisonnable, suivi d’une issue claire, protège le parcours sans pénaliser la maladresse.",
          },
        ],
      },
      {
        id: "measure",
        title: "Ce qu’il faut mesurer",
        blocks: [
          {
            type: "p",
            text: "Le taux d’approbation ne dit presque rien de la qualité d’un parcours. Ces cinq mesures en disent davantage.",
          },
          {
            type: "table",
            caption: "Cinq mesures d’un parcours de vérification",
            columns: ["Mesure", "Ce qu’elle révèle"],
            rows: [
              [
                "Achèvement par étape",
                "L’endroit précis où les personnes s’arrêtent : consentement, recto, verso ou visage.",
              ],
              ["Reprises par prise de vue", "Une consigne peu claire, ou un contrôle de qualité trop sévère."],
              [
                "Temps entre l’ouverture du lien et la décision",
                "La longueur réelle du parcours, du point de vue du client.",
              ],
              [
                "Part des dossiers envoyés en revue",
                "La charge qui retombe sur votre équipe, et l’attente imposée au client.",
              ],
              [
                "Motifs de refus, par fréquence",
                "Ce qui relève de la fraude, et ce qui relève d’un document simplement non pris en charge.",
              ],
            ],
          },
          {
            type: "p",
            text: "Suivies dans le temps, ces mesures transforment une impression, celle d’un parcours trop long, en un constat sur lequel on peut agir.",
          },
        ],
      },
      {
        id: "balance",
        title: "Fluidité et rigueur ne s’opposent pas",
        blocks: [
          {
            type: "p",
            text: "On présente souvent la vérification d’identité comme un arbitrage : plus de contrôle, donc plus de friction. C’est vrai des contrôles mal placés. Ce ne l’est pas des contrôles bien conçus.",
          },
          {
            type: "p",
            text: "Signaler un reflet au moment de la prise améliore en même temps l’expérience du client et la qualité de la lecture. Distinguer la reprise du refus réduit les abandons et assainit les statistiques de fraude. Les parcours les plus sûrs sont rarement les plus pénibles. Ce sont ceux où chaque demande faite au client a une raison, et où cette raison lui est dite.",
          },
        ],
      },
    ],
  },

  "aml-screening-false-positives": {
    category: "Conformité",
    title: "Criblage : une correspondance n’est pas une culpabilité",
    description:
      "Sanctions, personnes politiquement exposées, proches : ce qu’un criblage cherche, pourquoi les homonymes le trompent, et comment qualifier une alerte sans y passer la journée.",
    takeaways: [
      "Vérifier une identité et cribler une personne répondent à deux questions différentes. La seconde n’a de sens qu’une fois la première résolue.",
      "Une sanction interdit. Une exposition politique impose de la vigilance. Les traiter de la même façon est une erreur dans les deux sens.",
      "Une alerte se qualifie avec des identifiants secondaires, et la conclusion se conserve : qui a conclu, quand, et pourquoi.",
    ],
    sections: [
      {
        id: "two-questions",
        title: "Qui est-ce, et faut-il s’en inquiéter ?",
        blocks: [
          {
            type: "p",
            text: "La vérification d’identité répond à une question : cette personne est-elle bien celle qu’elle prétend être ? Le criblage en pose une seconde : sachant qui elle est, y a-t-il une raison de ne pas entrer en relation avec elle, ou de le faire avec précaution ?",
          },
          {
            type: "p",
            text: "L’ordre a son importance. Cribler un nom déclaré, sans l’avoir vérifié, revient à chercher dans les listes le nom que la personne a bien voulu vous donner. Le criblage prend toute sa valeur lorsqu’il porte sur une identité établie : un nom lu sur une pièce, une date de naissance contrôlée, une nationalité connue.",
          },
        ],
      },
      {
        id: "categories",
        title: "Ce que l’on cherche",
        blocks: [
          {
            type: "table",
            caption: "Les catégories d’un criblage",
            columns: ["Catégorie", "De quoi il s’agit", "Ce que cela implique"],
            rows: [
              [
                "Sanctions",
                "Personnes visées par des mesures restrictives ou un gel d’avoirs",
                "Une interdiction. La relation ne peut pas être nouée.",
              ],
              [
                "Personnes politiquement exposées",
                "Personnes qui exercent ou ont exercé une fonction publique importante",
                "Pas une interdiction : une vigilance renforcée, notamment sur l’origine des fonds.",
              ],
              [
                "Proches et associés",
                "Famille et relations d’affaires connues d’une personne exposée",
                "La même vigilance, parce que l’entourage peut servir d’intermédiaire.",
              ],
              [
                "Exclusions et infractions",
                "Personnes écartées de marchés publics ou de financements, ou associées à des faits criminels",
                "Un élément de contexte, à apprécier selon votre activité.",
              ],
            ],
          },
          {
            type: "p",
            text: "La confusion la plus fréquente consiste à traiter une personne politiquement exposée comme une personne sanctionnée. Un ancien ministre a le droit d’ouvrir un compte. Ce qui vous est demandé, c’est de savoir à qui vous avez affaire et d’adapter votre niveau de vigilance.",
          },
        ],
      },
      {
        id: "names",
        title: "Pourquoi les noms trompent",
        blocks: [
          {
            type: "p",
            text: "Une liste de sanctions est, pour l’essentiel, une liste de noms. Et un nom est un très mauvais identifiant.",
          },
          {
            type: "list",
            items: [
              "**Les homonymes.** Plus un nom est courant, plus il est probable qu’il soit aussi celui de quelqu’un d’autre.",
              "**Les translittérations.** Un nom écrit à l’origine en arabe, en cyrillique ou en chinois possède plusieurs orthographes latines, toutes correctes.",
              "**Les alias.** Les listes recensent des noms d’usage, des noms de jeunesse et des variantes, qui multiplient les occasions de correspondance.",
              "**L’ordre et la composition.** Nom puis prénom, prénom puis nom, nom composé, particule : deux fiches de la même personne ne se présentent pas toujours de la même façon.",
            ],
          },
          {
            type: "p",
            text: "Pour ne pas manquer une vraie correspondance malgré ces variations, un moteur de criblage compare de façon approximative. C’est nécessaire. C’est aussi ce qui produit les fausses alertes : en acceptant qu’un nom ressemble à un autre sans lui être identique, on accepte de signaler des personnes qui n’ont rien à voir avec la fiche.",
          },
        ],
      },
      {
        id: "threshold",
        title: "Le seuil : deux façons de se tromper",
        blocks: [
          {
            type: "p",
            text: "Chaque correspondance reçoit un score de ressemblance, et un seuil décide de ce qui remonte à un analyste. Régler ce seuil revient à choisir entre deux erreurs.",
          },
          {
            type: "p",
            text: "Trop bas, il noie l’équipe sous des alertes sans objet. Le danger n’est pas seulement le temps perdu. Un analyste qui écarte des homonymes à longueur de journée finit par écarter sans regarder, et la vraie correspondance passe avec les autres.",
          },
          {
            type: "p",
            text: "Trop haut, il laisse passer une personne désignée dont le nom était orthographié autrement. Cette erreur est plus rare, et beaucoup plus grave.",
          },
          {
            type: "highlight",
            text: "Un bon criblage ne cherche pas à supprimer les alertes. Il cherche à rendre chacune d’elles rapide à qualifier.",
          },
        ],
      },
      {
        id: "qualify",
        title: "Qualifier une alerte en quelques minutes",
        blocks: [
          {
            type: "p",
            text: "Ce qui distingue une alerte exploitable d’une alerte pénible, c’est ce qu’elle apporte avec elle. Un nom et un score ne suffisent pas. L’analyste a besoin de voir, côte à côte, ce qui concorde et ce qui diverge.",
          },
          {
            type: "list",
            items: [
              "**La date de naissance.** C’est le discriminant le plus efficace. Un homonyme né vingt ans plus tôt s’écarte d’un coup d’œil.",
              "**La nationalité et le pays de résidence.** Une divergence ne suffit pas à écarter, mais elle pèse.",
              "**La catégorie et la liste d’origine.** Une fiche de sanctions et une mention d’exposition politique ne se traitent pas avec la même urgence.",
              "**La source et sa date.** Une correspondance doit pouvoir être retrouvée et vérifiée à l’endroit d’où elle vient.",
            ],
          },
          {
            type: "p",
            text: "La leçon pratique est simple : plus l’identité soumise est complète, plus le résultat est précis. Cribler un nom seul garantit une longue liste d’homonymes. Cribler un nom, une date de naissance et une nationalité réduit cette liste à ce qui mérite réellement un regard.",
          },
        ],
      },
      {
        id: "record",
        title: "Une conclusion se conserve",
        blocks: [
          {
            type: "p",
            text: "Écarter une alerte est une décision, au même titre qu’en confirmer une. Elle doit laisser une trace : qui a conclu, à quelle date, pour quel motif. Une conclusion motivée par une date de naissance différente est vérifiable. Une alerte fermée sans commentaire ne l’est pas.",
          },
          {
            type: "p",
            text: "Cette trace sert deux fois. Elle permet de justifier la décision si elle est contestée. Et elle évite de refaire le même travail lorsque la même personne est criblée de nouveau.",
          },
          {
            type: "p",
            text: "Car un criblage est une photographie. Il dit ce que les listes contenaient à une date donnée, et les listes changent. Un résultat sans correspondance vaut pour le moment où il a été obtenu. C’est pour cette raison que la date et la source de chaque consultation font partie du dossier.",
          },
          {
            type: "note",
            title: "Ce que le criblage ne fait pas",
            text: "Il ne décide pas à votre place. Un outil signale, explique et conserve. L’analyse de risque, les déclarations et la décision d’entrer en relation restent celles de votre établissement.",
          },
        ],
      },
    ],
  },

  "readable-is-not-authentic": {
    category: "Authenticité",
    title: "Une pièce lisible n’est pas encore une pièce vraie",
    description:
      "Lire un nom, une date et un numéro répond à une question. Savoir si la carte ressemble à l’édition qu’elle prétend être en est une autre. Les confondre laisse passer une copie soignée.",
    takeaways: [
      "La lecture extrait les champs. L’authenticité visuelle compare la mise en page à une édition connue.",
      "Un élément fixe, un logo ou un libellé, se juge autrement qu’un nom ou une date, qui changent d’une carte à l’autre.",
      "Une mise en page conforme ne suffit pas à approuver : la pièce doit encore être en cours de validité, et la personne présente.",
    ],
    sections: [
      {
        id: "two-readings",
        title: "Deux lectures de la même photo",
        blocks: [
          {
            type: "p",
            text: "Une photo de pièce d’identité peut être nette, complète et parfaitement lisible. Le nom se détache, la date d’expiration aussi, le numéro ne laisse aucun doute. On a alors envie de conclure que la pièce est bonne.",
          },
          {
            type: "p",
            text: "Cette conclusion va trop vite. La lecture dit ce qui est écrit. Elle ne dit pas si ce qui est écrit l’a été sur le bon support, au bon endroit, avec les éléments que cette édition porte toujours au même endroit.",
          },
          {
            type: "highlight",
            text: "Une copie peut être lisible. C’est même ce qu’on lui demande.",
          },
        ],
      },
      {
        id: "layout",
        title: "Ce que la mise en page raconte",
        blocks: [
          {
            type: "p",
            text: "Chaque édition d’une pièce a une géométrie. Le titre occupe une place, le portrait une autre, les libellés imprimés ne bougent pas d’une carte à l’autre. Les champs variables, eux, changent : le nom, la date, le numéro. On ne les compare pas à un modèle. On vérifie qu’ils sont là où l’édition les attend.",
          },
          {
            type: "table",
            caption: "Deux sortes d’éléments, deux contrôles",
            columns: ["Élément", "Ce qu’on vérifie", "Pourquoi"],
            rows: [
              [
                "Élément fixe",
                "Sa ressemblance avec la référence de l’édition",
                "Un logo, un titre ou un libellé imprimé doit être le même sur toutes les cartes de cette édition.",
              ],
              [
                "Champ variable",
                "Sa présence et sa position",
                "Le texte change d’une personne à l’autre. Ce qui doit rester stable, c’est l’endroit où il est écrit.",
              ],
              [
                "Zone de portrait",
                "Sa présence à l’emplacement prévu",
                "Une carte sans portrait, ou avec un portrait décalé, n’a pas la mise en page de l’édition.",
              ],
            ],
          },
          {
            type: "p",
            text: "Avant cette comparaison, la carte est redressée. Une photo prise de biais déforme les distances. Tant que les quatre coins ne sont pas ramenés à plat, un décalage peut n’être qu’un effet de perspective.",
          },
        ],
      },
      {
        id: "known-edition",
        title: "On ne juge que ce que l’on connaît",
        blocks: [
          {
            type: "p",
            text: "La comparaison suppose une édition de référence : une face, une version, un gabarit. Sans cette référence, le moteur peut encore lire la pièce. Il ne peut pas dire qu’elle ressemble à un modèle qu’il n’a pas.",
          },
          {
            type: "p",
            text: "C’est une limite utile. Inventer une authenticité pour une édition inconnue reviendrait à approuver sur une impression. Une pièce dont le recto n’a pas de gabarit ne peut donc pas être approuvée : le doute est conservé, pas comblé.",
          },
          {
            type: "note",
            title: "Le verso suit la même règle, avec une nuance",
            text: "Le verso n’est mesuré que si son gabarit est chargé. L’absence de gabarit au verso ne se traite pas comme un recto inconnu, parce que toutes les pièces n’ont pas un verso à contrôler de la même façon.",
          },
        ],
      },
      {
        id: "verdicts",
        title: "Conforme, à vérifier, suspect",
        blocks: [
          {
            type: "p",
            text: "Le contrôle d’authenticité ne rend pas un sentiment. Il rend un verdict, et ce verdict a un effet sur la décision.",
          },
          {
            type: "steps",
            items: [
              {
                title: "Conforme",
                text: "La mise en page correspond à l’édition reconnue. L’authenticité peut être comptée comme acceptée. Les autres contrôles restent nécessaires.",
              },
              {
                title: "À vérifier",
                text: "La carte n’a pas pu être alignée, ou l’écart n’est pas assez net pour trancher. Si une reprise est encore possible, la photo est redemandée. Sinon, l’approbation est bloquée.",
              },
              {
                title: "Suspect",
                text: "L’écart avec le gabarit est trop important. L’approbation est bloquée. Un analyste ne peut pas passer outre : une revue ne remplace pas un contrôle d’authenticité.",
              },
            ],
          },
          {
            type: "p",
            text: "Un alignement manqué n’est pas une fraude. La photo a été prise de trop près, de trop loin, ou sur un fond qui se confond avec la carte. Tant qu’il reste un essai, on redemande l’image plutôt que de clore le dossier.",
          },
        ],
      },
      {
        id: "limits",
        title: "Ce que la mise en page ne prouve pas",
        blocks: [
          {
            type: "p",
            text: "Une mise en page conforme dit que la photo ressemble à l’édition attendue. Elle ne dit pas que le titulaire est la personne filmée. Elle ne dit pas non plus, à elle seule, que l’objet photographié est une carte physique plutôt qu’un écran ou une photocopie. La présence et le visage restent des contrôles distincts.",
          },
          {
            type: "p",
            text: "Le score affiché sur une zone n’est pas non plus la décision. La décision se prend zone par zone, puis se résume. Une moyenne rassurante peut cacher un élément fixe qui ne correspond pas.",
          },
          {
            type: "highlight",
            text: "Lire la pièce et reconnaître son édition sont deux preuves. Aucune des deux ne remplace l’autre.",
          },
        ],
      },
    ],
  },

  "the-device-behind-the-photo": {
    category: "Risque appareil",
    title: "La photo ne dit rien de l’appareil",
    description:
      "Une image nette peut venir d’un téléphone tenu à la main, ou d’un programme qui pilote le navigateur. Le contrôle de l’appareil a lieu avant la première photo, et il ne se lit pas dans les pixels.",
    takeaways: [
      "Le contrôle de l’appareil commence après le consentement et avant la capture. Sans lui, aucune photo n’est acceptée.",
      "Un navigateur automatisé ou une caméra virtuelle arrêtent le parcours. Des tentatives trop rapprochées envoient le dossier en revue.",
      "L’adresse IP n’est pas conservée en clair. Le signal sert à compter et à décider, pas à constituer un fichier d’adresses.",
    ],
    sections: [
      {
        id: "before-the-photo",
        title: "Avant la première photo",
        blocks: [
          {
            type: "p",
            text: "On juge souvent une vérification à ses images : la pièce est-elle nette, le visage est-il présent ? Ces questions comptent. Elles arrivent pourtant après une autre, plus discrète : d’où vient la session qui s’apprête à photographier ?",
          },
          {
            type: "p",
            text: "Après le consentement, le navigateur envoie un relevé. La personne ne le remplit pas. Le serveur en tire une empreinte, compte les tentatives, et décide si la capture peut commencer. Tant que ce contrôle n’est pas enregistré, le dépôt de la pièce est refusé.",
          },
          {
            type: "highlight",
            text: "Une photo irréprochable ne rachète pas une session qui n’aurait pas dû commencer.",
          },
        ],
      },
      {
        id: "strong-signals",
        title: "Deux signaux qui arrêtent la capture",
        blocks: [
          {
            type: "p",
            text: "Certains écarts ne se discutent pas au moment de la photo. Ils ferment le parcours avant qu’une image soit prise.",
          },
          {
            type: "list",
            items: [
              "**Le navigateur est piloté par un programme.** Un parcours humain et un parcours automatisé ne laissent pas les mêmes traces. Si l’automatisation est établie, la capture est refusée.",
              "**La caméra est une caméra virtuelle.** Le nom déclaré par l’appareil suffit à la reconnaître. Une caméra virtuelle est l’outil ordinaire d’un flux préparé à l’avance.",
            ],
          },
          {
            type: "p",
            text: "Le message montré à la personne ne nomme ni l’empreinte, ni la caméra, ni le détail technique. Elle apprend que le parcours ne peut pas continuer, pas comment le contourner.",
          },
        ],
      },
      {
        id: "velocity",
        title: "Trop de tentatives, trop vite",
        blocks: [
          {
            type: "p",
            text: "Un client honnête recommence parfois : la photo est floue, le reflet revient, le lien a expiré. Un fraudeur recommence autrement. Il essaie, ajuste, et recommence encore, souvent depuis le même appareil ou la même connexion.",
          },
          {
            type: "p",
            text: "La vélocité compte ces reprises dans une fenêtre de temps. Elle regarde l’appareil, l’adresse, et le compte lorsque celui-ci est connu. Un dépassement n’arrête pas forcément la photo. Il empêche l’approbation automatique : le dossier part en revue, avec le motif conservé.",
          },
          {
            type: "table",
            caption: "Trois comptes, une même idée",
            columns: ["Ce qui est compté", "Ce que cela signale"],
            rows: [
              ["L’appareil", "Le même téléphone ou le même navigateur revient trop souvent."],
              ["L’adresse", "Plusieurs parcours partent de la même connexion en peu de temps."],
              ["Le compte", "La même référence enchaîne les tentatives."],
            ],
          },
          {
            type: "note",
            title: "Un signal de revue n’est pas un refus",
            text: "La revue appareil est notée pendant le parcours, mais le statut de revue n’est posé qu’à la fin. Le poser trop tôt empêcherait la photo et le visage, alors que l’analyste a besoin de les voir.",
          },
        ],
      },
      {
        id: "what-is-kept",
        title: "Ce qui est gardé, et ce qui ne l’est pas",
        blocks: [
          {
            type: "p",
            text: "Le relevé brut du navigateur n’est pas conservé. L’empreinte est un condensé : deux relevés identiques donnent le même résultat, sans garder la fiche d’origine. L’adresse IP suit la même discipline. Elle est condensée, jamais écrite en clair dans le dossier, la réponse ou l’audit.",
          },
          {
            type: "p",
            text: "Cette retenue a un prix, et il faut le dire. Certains contrôles de réseau, le pays de connexion, un VPN ou un nœud Tor, ne sont pas encore tranchés par un fournisseur. Tant qu’ils ne le sont pas, ils restent indisponibles : ils ne changent pas la décision, et ils ne doivent pas être présentés comme des contrôles faits.",
          },
        ],
      },
      {
        id: "together",
        title: "L’appareil complète la pièce, il ne la remplace pas",
        blocks: [
          {
            type: "p",
            text: "Un appareil ordinaire ne prouve pas que la pièce est vraie. Une pièce conforme ne prouve pas que la session est humaine. Les deux analyses se rejoignent seulement à la décision.",
          },
          {
            type: "p",
            text: "C’est pour cela qu’une revue appareil déjà notée empêche l’approbation, même si la pièce et le visage concordent. L’analyste voit alors l’ensemble : les images, les champs, et le signal qui a empêché de conclure seul.",
          },
          {
            type: "highlight",
            text: "Le risque appareil ne se voit pas sur la photo. C’est précisément pour cela qu’il faut le relever ailleurs.",
          },
        ],
      },
    ],
  },

  "recognise-without-asking-again": {
    category: "Authentification",
    title: "Reconnaître un client sans lui redemander sa pièce",
    description:
      "Une fois l’identité vérifiée, certaines opérations demandent seulement de confirmer que la même personne est là. Redemander le passeport à chaque virement fatigue le client et ne répond pas mieux à la question.",
    takeaways: [
      "L’authentification biométrique répond à une question fermée : est-ce bien la personne annoncée ? Elle ne cherche pas à identifier un inconnu.",
      "Une référence ne naît que d’une vérification d’identité approuvée. On ne peut pas enrôler un visage à la main.",
      "Le consentement, la présence, puis la comparaison : le même ordre que lors de la première vérification.",
    ],
    sections: [
      {
        id: "another-question",
        title: "Une autre question que la première fois",
        blocks: [
          {
            type: "p",
            text: "La vérification d’identité établit qui est la personne. Elle lit une pièce, confirme une présence, compare un visage. C’est le bon outil pour entrer en relation. Ce n’est pas toujours le bon outil pour la suite.",
          },
          {
            type: "p",
            text: "Avant un virement, un changement de coordonnées ou une reprise d’accès, vous savez déjà qui devrait agir. La question n’est plus « qui est-ce ? ». C’est « est-ce bien cette personne, maintenant ? ».",
          },
          {
            type: "highlight",
            text: "Redemander la pièce répond à une question que vous avez déjà résolue.",
          },
        ],
      },
      {
        id: "enrolment",
        title: "La référence vient d’une identité vérifiée",
        blocks: [
          {
            type: "p",
            text: "L’authentification compare le visage présent à une référence déjà enrôlée. Cette référence ne se crée pas dans un formulaire. Elle naît après une vérification d’identité approuvée en production, lorsque l’enrôlement est activé et que votre référence client a été transmise.",
          },
          {
            type: "p",
            text: "Sans enrôlement actif, aucune session n’est ouverte. Un visage ne peut pas être ajouté à la main. Chaque référence remonte ainsi à un dossier d’identité, et non à une photo déposée sans contrôle.",
          },
          {
            type: "note",
            title: "Deux éléments distincts",
            text: "Supprimer le dossier d’identité ne révoque pas la référence faciale. Pour faire disparaître cette référence, il faut révoquer l’enrôlement.",
          },
        ],
      },
      {
        id: "closed-question",
        title: "Comparer, sans identifier",
        blocks: [
          {
            type: "p",
            text: "La session ne parcourt pas une base pour trouver à qui appartient un visage. Elle reçoit une personne annoncée, retrouve sa référence, et répond par oui ou par non, avec les motifs.",
          },
          {
            type: "p",
            text: "Cette limite est une protection. Un système qui chercherait le visage le plus proche dans toute une population ferait autre chose : de l’identification. Ici, la question reste fermée. Si la référence n’existe pas, il n’y a rien à comparer.",
          },
          {
            type: "list",
            items: [
              "**Confirmation d’une opération sensible.** Un virement ou un paiement n’est autorisé que si le visage correspond à la référence.",
              "**Changement de coordonnées.** Un nouvel e-mail, un nouveau téléphone ou un nouveau bénéficiaire demandent la même confirmation.",
              "**Reprise d’accès.** Un mot de passe oublié ou un compte bloqué peuvent se rouvrir par le visage, sans redemander la pièce.",
              "**Nouvel appareil.** Une connexion inhabituelle demande une preuve de présence, pas seulement un secret.",
            ],
          },
        ],
      },
      {
        id: "same-order",
        title: "Le même ordre que la première fois",
        blocks: [
          {
            type: "p",
            text: "Le parcours tient en peu d’étapes, et leur ordre ne change pas. Votre système ouvre la session. La personne reçoit un lien valable une heure et l’ouvre sur son téléphone. Elle accepte le traitement de son visage avant que la caméra s’ouvre. La présence est confirmée. Ensuite seulement, le visage est comparé à la référence.",
          },
          {
            type: "p",
            text: "Si la personne refuse, la session se clôt sans capture. Le consentement n’a de valeur que si le refus est possible. Prévoyez alors une autre voie : votre support, ou un passage en agence.",
          },
          {
            type: "p",
            text: "L’image prise pendant la session est supprimée à la fin. La comparaison s’appuie sur une représentation technique du visage enrôlé. L’image de la vérification d’origine reste dans le dossier d’identité ; elle n’est pas relue pendant l’authentification.",
          },
        ],
      },
      {
        id: "not-a-substitute",
        title: "Ce n’est pas une seconde vérification d’identité",
        blocks: [
          {
            type: "p",
            text: "L’authentification ne relit pas la pièce, ne revérifie pas la date d’expiration, et ne remplace pas un criblage. Elle suppose que ces contrôles ont déjà eu lieu, ou qu’ils ont lieu ailleurs, au moment qui leur revient.",
          },
          {
            type: "p",
            text: "Elle ne dispose pas non plus d’un bac à sable. Une référence naît d’une identité réellement vérifiée : le service fonctionne sur une intégration de production.",
          },
          {
            type: "highlight",
            text: "La première vérification dit qui est la personne. Les suivantes disent seulement qu’elle est revenue.",
          },
        ],
      },
    ],
  },

  "the-portrait-on-the-document": {
    category: "Biométrie",
    title: "Le portrait de la pièce pose une question fermée",
    description:
      "Le contrôle de présence dit qu’une personne est là. La comparaison dit si ce visage ressemble à celui qui est imprimé sur la pièce. Ce degré de ressemblance ne remplace ni la lecture de la pièce, ni le jugement de son authenticité.",
    takeaways: [
      "La comparaison commence seulement après une présence confirmée, et elle porte sur l’image retenue par ce contrôle.",
      "Un degré de ressemblance n’est pas un oui. Sous un seuil, le dossier est refusé. Entre deux seuils, il passe en revue.",
      "Un visage qui correspond n’approuve pas une pièce déjà envoyée en revue, et ne rend pas vraie une pièce fausse.",
    ],
    sections: [
      {
        id: "closed-question",
        title: "Deux images, une seule question",
        blocks: [
          {
            type: "p",
            text: "Une fois la pièce lue et la présence confirmée, il reste une question étroite : le visage de la personne présente ressemble-t-il au portrait imprimé sur cette pièce ? La comparaison ne cherche pas un nom dans une base. Elle ne dit pas non plus que la pièce est authentique. Elle mesure une ressemblance entre deux images.",
          },
          {
            type: "p",
            text: "L’image du visage n’est pas une photo choisie ensuite dans la galerie. C’est l’image retenue par le contrôle de présence. Si ce contrôle échoue, la comparaison n’a pas lieu. Comparer d’abord, et vérifier la présence ensuite, reviendrait à noter la ressemblance d’une image dont on ne sait pas encore d’où elle vient.",
          },
          {
            type: "highlight",
            text: "La présence dit que quelqu’un est là. Le portrait dit seulement à qui ce quelqu’un doit ressembler.",
          },
        ],
      },
      {
        id: "printed-portrait",
        title: "Un portrait imprimé n’est pas un selfie",
        blocks: [
          {
            type: "p",
            text: "Le portrait d’une pièce a souvent plusieurs années. Il est petit, parfois mal éclairé, parfois barré d’un reflet ou d’un hologramme. La personne a pu changer de lunettes, de barbe, de coiffure. Une comparaison sérieuse doit accepter une part de cet écart, sans transformer toute différence en fraude.",
          },
          {
            type: "p",
            text: "L’inverse est tout aussi vrai. Une forte ressemblance peut venir d’un sosie, d’un frère ou d’une sœur, ou d’un portrait déjà falsifié sur la carte. Le score dit que deux visages se ressemblent. Il ne dit pas que la carte a été délivrée à la personne présente.",
          },
          {
            type: "list",
            items: [
              "**Le temps.** Un passeport peut avoir été délivré des années plus tôt. Le visage a changé, le portrait non.",
              "**La prise de vue.** Un reflet sur le portrait, une photo de pièce trop sombre, un visage coupé : la ressemblance baisse sans qu’il y ait imposture.",
              "**L’absence de visage.** Si aucun visage comparable n’est trouvé sur la pièce, il n’y a pas de correspondance à retenir.",
            ],
          },
        ],
      },
      {
        id: "score",
        title: "Un nombre, puis une décision",
        blocks: [
          {
            type: "p",
            text: "La comparaison rend un degré de ressemblance. Ce nombre n’est pas une probabilité que la personne soit bien celle de la pièce. Il ne se lit pas comme « 90 % sûr ». Il sert seulement à placer le dossier d’un côté ou de l’autre d’une règle écrite à l’avance.",
          },
          {
            type: "steps",
            items: [
              {
                title: "Sous le seuil de refus",
                text: "La ressemblance est trop faible. Le dossier est refusé, avec le motif de non-correspondance. Une revue humaine ne peut pas transformer ce refus en approbation : la preuve de correspondance manque.",
              },
              {
                title: "Entre les deux seuils",
                text: "La ressemblance est incertaine. Le dossier passe en revue. Un analyste regarde le portrait et le visage, puis confirme ou non. C’est la zone où l’âge, la lumière et l’impression du portrait demandent un regard humain.",
              },
              {
                title: "Au-dessus du seuil d’approbation",
                text: "La ressemblance suffit pour cette règle. La présence a déjà été confirmée. Le visage peut alors contribuer à l’approbation, si la pièce elle-même n’appelle pas une revue.",
              },
            ],
          },
          {
            type: "note",
            title: "Une organisation peut resserrer, pas assouplir",
            text: "Les seuils par défaut peuvent être relevés. Ils ne peuvent pas être abaissés sous le plancher de la plateforme. Une politique plus stricte envoie davantage de dossiers en refus ou en revue. Elle ne peut pas faire accepter une ressemblance que le plancher refuse.",
          },
        ],
      },
      {
        id: "review-stays",
        title: "Le visage ne corrige pas la pièce",
        blocks: [
          {
            type: "p",
            text: "Si la lecture de la pièce a déjà conclu à un refus, le parcours s’arrête avant le visage. Si elle a conclu à une revue, un visage qui correspond ne transforme pas cette revue en approbation. Les motifs de la pièce restent au dossier, à côté de ceux du visage.",
          },
          {
            type: "p",
            text: "Cette séparation évite une confusion fréquente. Une personne peut parfaitement ressembler au portrait d’une carte expirée, d’une carte hors liste, ou d’une carte dont la bande contredit le nom imprimé. La ressemblance répond alors à sa question, et la pièce répond à la sienne. Les deux réponses restent distinctes.",
          },
          {
            type: "highlight",
            text: "Un visage conforme sur une pièce douteuse laisse un dossier douteux.",
          },
        ],
      },
      {
        id: "limits",
        title: "Ce que la comparaison ne ferme pas",
        blocks: [
          {
            type: "p",
            text: "La comparaison ne relit pas la date d’expiration, ne recalcule pas la bande de lecture optique, et ne juge pas la mise en page. Elle ne remplace pas non plus le criblage : ressembler au portrait ne dit rien des listes de sanctions ou des personnes politiquement exposées.",
          },
          {
            type: "p",
            text: "Elle ne sert pas davantage à retrouver un client déjà vérifié. Cette autre question, confirmer qu’une personne revient sans lui redemander sa pièce, appartient à l’authentification biométrique, et elle s’appuie sur une référence enrôlée après une première vérification approuvée.",
          },
          {
            type: "p",
            text: "Pour le dossier, le résultat utile n’est donc pas le nombre seul. C’est la décision, accompagnée de son motif : correspondance, ressemblance incertaine, ou non-correspondance. Un analyste, un support et un contrôle ultérieur peuvent alors relire ce qui a été conclu, sans devoir réinventer le sens du score.",
          },
        ],
      },
    ],
  },
};
