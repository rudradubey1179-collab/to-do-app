package com.example.data.database

import com.example.data.model.MasteryNode
import com.example.data.model.SkillTrack

object MasterySyllabusDefaults {

  /**
   * Complete, authentic JEE Mains & Advanced Syllabus:
   * 1. Physics (26 foundational chapters across Class 11 and Class 12)
   * 2. Chemistry (22 comprehensive Physical, Organic, and Inorganic chapters)
   * 3. Mathematics (26 rigorous chapters covering Algebra, Calculus, Coordinate Geometry & Vectors)
   */
  fun getDefaultNodes(): List<MasteryNode> {
    val list = mutableListOf<MasteryNode>()
    var order = 0

    // ==========================================
    // 01. JEE PHYSICS (Class 11 & 12)
    // ==========================================
    val physicsChapters = listOf(
      // Class 11 Physics
      Triple("Units, Dimensions & Errors", 11, true),
      Triple("Kinematics (1D & 2D Motion, Projectile)", 11, true),
      Triple("Newton's Laws of Motion & Friction", 11, true),
      Triple("Work, Energy & Power", 11, true),
      Triple("Center of Mass & Collision", 11, true),
      Triple("Rotational Motion & Moment of Inertia", 11, true),
      Triple("Gravitation & Planetary Motion", 11, false),
      Triple("Mechanical Properties of Solids (Elasticity)", 11, false),
      Triple("Fluid Mechanics & Surface Tension", 11, true),
      Triple("Thermal Properties of Matter & Calorimetry", 11, false),
      Triple("Thermodynamics & Heat Engines", 11, true),
      Triple("Kinetic Theory of Gases (KTG)", 11, false),
      Triple("Simple Harmonic Motion (SHM)", 11, true),
      Triple("Waves & Sound (Doppler Effect)", 11, true),

      // Class 12 Physics
      Triple("Electrostatics (Coulomb's Law & Gauss Theorem)", 12, true),
      Triple("Electric Potential & Capacitance", 12, true),
      Triple("Current Electricity & Circuit Laws", 12, true),
      Triple("Moving Charges & Magnetic Field (Biot-Savart)", 12, true),
      Triple("Magnetism & Matter", 12, false),
      Triple("Electromagnetic Induction (Faraday & Lenz)", 12, true),
      Triple("Alternating Current (LCR Resonance)", 12, true),
      Triple("Electromagnetic Waves", 12, false),
      Triple("Ray Optics & Optical Instruments", 12, true),
      Triple("Wave Optics (Interference & Diffraction)", 12, true),
      Triple("Dual Nature of Radiation & Matter (Photoelectric)", 12, true),
      Triple("Atoms & Nuclei", 12, false),
      Triple("Semiconductor Devices & Logic Gates", 12, true)
    )

    physicsChapters.forEach { (title, grade, isHighYield) ->
      list.add(
        MasteryNode(
          track = SkillTrack.PHYSICS,
          title = title,
          categoryLevel = grade,
          displayOrder = order++,
          isPriority = isHighYield,
          notesText = if (isHighYield) "### JEE High-Yield Weightage\n- Formulae: Memorize standard derivations\n- PYQ Focus: Last 5 years JEE Mains & Advanced" else ""
        )
      )
    }

    // ==========================================
    // 02. JEE CHEMISTRY (Physical, Inorganic & Organic)
    // ==========================================
    val chemistryChapters = listOf(
      // Class 11 Chemistry
      Triple("Some Basic Concepts of Chemistry (Mole Concept)", 11, true),
      Triple("Structure of Atom & Quantum Numbers", 11, true),
      Triple("Classification of Elements & Periodicity", 11, false),
      Triple("Chemical Bonding & Molecular Structure", 11, true),
      Triple("Thermodynamics & Thermochemistry", 11, true),
      Triple("Chemical & Ionic Equilibrium", 11, true),
      Triple("Redox Reactions", 11, false),
      Triple("Hydrogen & s-Block Elements", 11, false),
      Triple("p-Block Elements (Group 13 & 14)", 11, false),
      Triple("General Organic Chemistry (GOC & Reaction Mechanism)", 11, true),
      Triple("Hydrocarbons (Alkanes, Alkenes, Alkynes & Aromatic)", 11, true),

      // Class 12 Chemistry
      Triple("Solutions & Colligative Properties", 12, true),
      Triple("Electrochemistry & Nernst Equation", 12, true),
      Triple("Chemical Kinetics & Rate Laws", 12, true),
      Triple("Surface Chemistry & Adsorption", 12, false),
      Triple("Coordination Compounds & Crystal Field Theory", 12, true),
      Triple("d and f Block Elements", 12, true),
      Triple("p-Block Elements (Group 15, 16, 17, 18)", 12, true),
      Triple("Haloalkanes & Haloarenes", 12, true),
      Triple("Alcohols, Phenols & Ethers", 12, true),
      Triple("Aldehydes, Ketones & Carboxylic Acids", 12, true),
      Triple("Amines & Diazonium Salts", 12, true),
      Triple("Biomolecules & Polymers", 12, false)
    )

    chemistryChapters.forEach { (title, grade, isHighYield) ->
      list.add(
        MasteryNode(
          track = SkillTrack.CHEMISTRY,
          title = title,
          categoryLevel = grade,
          displayOrder = order++,
          isPriority = isHighYield,
          notesText = "### Chemistry Notes\n- NCERT Tables & Exceptions revised\n- Reaction mechanisms & named reactions verified"
        )
      )
    }

    // ==========================================
    // 03. JEE MATHEMATICS (Class 11 & 12)
    // ==========================================
    val mathChapters = listOf(
      // Class 11 Mathematics
      Triple("Sets, Relations & Functions", 11, true),
      Triple("Trigonometric Functions & Equations", 11, true),
      Triple("Complex Numbers & Quadratic Equations", 11, true),
      Triple("Linear Inequalities", 11, false),
      Triple("Permutations & Combinations (P&C)", 11, true),
      Triple("Binomial Theorem & Expansions", 11, true),
      Triple("Sequences & Series (AP, GP, HP, AGP)", 11, true),
      Triple("Straight Lines & Pair of Lines", 11, true),
      Triple("Conic Sections (Circle, Parabola, Ellipse, Hyperbola)", 11, true),
      Triple("Mathematical Reasoning & Statistics", 11, false),

      // Class 12 Mathematics
      Triple("Matrices & Determinants", 12, true),
      Triple("Limits, Continuity & Differentiability", 12, true),
      Triple("Differentiation & Method of Differentiation", 12, true),
      Triple("Application of Derivatives (Tangent, Normal, Monotonicity, Maxima)", 12, true),
      Triple("Indefinite Integrals & Integration Techniques", 12, true),
      Triple("Definite Integrals & Properties", 12, true),
      Triple("Area Under Curves (Definite Integration)", 12, true),
      Triple("Differential Equations & Variable Separable", 12, true),
      Triple("Vector Algebra & Cross Product", 12, true),
      Triple("Three Dimensional Geometry (Lines & Planes)", 12, true),
      Triple("Probability & Bayes Theorem", 12, true),
      Triple("Linear Programming", 12, false),
      Triple("Inverse Trigonometric Functions (ITF)", 12, true),
      Triple("Properties of Triangles (SOT)", 11, false),
      Triple("Mathematical Induction", 11, false),
      Triple("Height & Distances", 11, false)
    )

    mathChapters.forEach { (title, grade, isHighYield) ->
      list.add(
        MasteryNode(
          track = SkillTrack.MATHEMATICS,
          title = title,
          categoryLevel = grade,
          displayOrder = order++,
          isPriority = isHighYield,
          notesText = "### Mathematics Drill Notes\n- Key Theorems: Monotonicity, Mean Value Theorem, Taylor series\n- Speed Techniques: Shortcut formulas for JEE Mains"
        )
      )
    }

    return list
  }
}

object JeeSyllabusDefaults {
  fun getDefaultChapters(): List<MasteryNode> = MasterySyllabusDefaults.getDefaultNodes()
}
