import { MasteryNodeEntity, SkillTrack } from './types'

const PHYSICS_CHAPTERS: [string, number, boolean][] = [
  ['Units, Dimensions & Errors', 11, true],
  ['Kinematics (1D & 2D Motion, Projectile)', 11, true],
  ["Newton's Laws of Motion & Friction", 11, true],
  ['Work, Energy & Power', 11, true],
  ['Center of Mass & Collision', 11, true],
  ['Rotational Motion & Moment of Inertia', 11, true],
  ['Gravitation & Planetary Motion', 11, false],
  ['Mechanical Properties of Solids (Elasticity)', 11, false],
  ['Fluid Mechanics & Surface Tension', 11, true],
  ['Thermal Properties of Matter & Calorimetry', 11, false],
  ['Thermodynamics & Heat Engines', 11, true],
  ['Kinetic Theory of Gases (KTG)', 11, false],
  ['Simple Harmonic Motion (SHM)', 11, true],
  ['Waves & Sound (Doppler Effect)', 11, true],
  ["Electrostatics (Coulomb's Law & Gauss Theorem)", 12, true],
  ['Electric Potential & Capacitance', 12, true],
  ['Current Electricity & Circuit Laws', 12, true],
  ['Moving Charges & Magnetic Field (Biot-Savart)', 12, true],
  ['Magnetism & Matter', 12, false],
  ['Electromagnetic Induction (Faraday & Lenz)', 12, true],
  ['Alternating Current (LCR Resonance)', 12, true],
  ['Electromagnetic Waves', 12, false],
  ['Ray Optics & Optical Instruments', 12, true],
  ['Wave Optics (Interference & Diffraction)', 12, true],
  ['Dual Nature of Radiation & Matter (Photoelectric)', 12, true],
  ['Atoms & Nuclei', 12, false],
  ['Semiconductor Devices & Logic Gates', 12, true]
]

const CHEMISTRY_CHAPTERS: [string, number, boolean][] = [
  ['Some Basic Concepts of Chemistry (Mole Concept)', 11, true],
  ['Structure of Atom & Quantum Numbers', 11, true],
  ['Classification of Elements & Periodicity', 11, false],
  ['Chemical Bonding & Molecular Structure', 11, true],
  ['Thermodynamics & Thermochemistry', 11, true],
  ['Chemical & Ionic Equilibrium', 11, true],
  ['Redox Reactions', 11, false],
  ['Hydrogen & s-Block Elements', 11, false],
  ['p-Block Elements (Group 13 & 14)', 11, false],
  ['General Organic Chemistry (GOC & Reaction Mechanism)', 11, true],
  ['Hydrocarbons (Alkanes, Alkenes, Alkynes & Aromatic)', 11, true],
  ['Solutions & Colligative Properties', 12, true],
  ['Electrochemistry & Nernst Equation', 12, true],
  ['Chemical Kinetics & Rate Laws', 12, true],
  ['Surface Chemistry & Adsorption', 12, false],
  ['Coordination Compounds & Crystal Field Theory', 12, true],
  ['d and f Block Elements', 12, true],
  ['p-Block Elements (Group 15, 16, 17, 18)', 12, true],
  ['Haloalkanes & Haloarenes', 12, true],
  ['Alcohols, Phenols & Ethers', 12, true],
  ['Aldehydes, Ketones & Carboxylic Acids', 12, true],
  ['Amines & Diazonium Salts', 12, true],
  ['Biomolecules & Polymers', 12, false]
]

const MATH_CHAPTERS: [string, number, boolean][] = [
  ['Sets, Relations & Functions', 11, true],
  ['Trigonometric Functions & Equations', 11, true],
  ['Complex Numbers & Quadratic Equations', 11, true],
  ['Linear Inequalities', 11, false],
  ['Permutations & Combinations (P&C)', 11, true],
  ['Binomial Theorem & Expansions', 11, true],
  ['Sequences & Series (AP, GP, HP, AGP)', 11, true],
  ['Straight Lines & Pair of Lines', 11, true],
  ['Conic Sections (Circle, Parabola, Ellipse, Hyperbola)', 11, true],
  ['Mathematical Reasoning & Statistics', 11, false],
  ['Matrices & Determinants', 12, true],
  ['Limits, Continuity & Differentiability', 12, true],
  ['Differentiation & Method of Differentiation', 12, true],
  ['Application of Derivatives (Tangent, Normal, Monotonicity, Maxima)', 12, true],
  ['Indefinite Integrals & Integration Techniques', 12, true],
  ['Definite Integrals & Properties', 12, true],
  ['Area Under Curves (Definite Integration)', 12, true],
  ['Differential Equations & Variable Separable', 12, true],
  ['Vector Algebra & Cross Product', 12, true],
  ['Three Dimensional Geometry (Lines & Planes)', 12, true],
  ['Probability & Bayes Theorem', 12, true],
  ['Linear Programming', 12, false],
  ['Inverse Trigonometric Functions (ITF)', 12, true],
  ['Properties of Triangles (SOT)', 11, false],
  ['Mathematical Induction', 11, false],
  ['Height & Distances', 11, false]
]

export function getDefaultMasteryNodes(): MasteryNodeEntity[] {
  const result: MasteryNodeEntity[] = []
  let order = 0
  const pushGroup = (subject: SkillTrack, items: [string, number, boolean][]) => {
    for (const [title, gradeLevel, isPriority] of items) {
      order += 1
      result.push({
        id: order,
        subject,
        title,
        gradeLevel,
        displayOrder: order - 1,
        lecturesDone: false,
        notesDone: false,
        dppDone: false,
        extraQuestionsDone: false,
        notesText: '',
        isPriority,
        questionsSolved: 0,
        mediumCount: 0,
        hardCount: 0,
        isOngoing: false,
        lastPracticedTimestamp: 0,
        bugTle: 0,
        bugEdgeCase: 0,
        bugPointer: 0,
        bugLogic: 0
      })
    }
  }
  pushGroup('PHYSICS', PHYSICS_CHAPTERS)
  pushGroup('CHEMISTRY', CHEMISTRY_CHAPTERS)
  pushGroup('MATHEMATICS', MATH_CHAPTERS)
  return result
}
