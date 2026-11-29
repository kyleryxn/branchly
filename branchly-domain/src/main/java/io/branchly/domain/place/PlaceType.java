package io.branchly.domain.place;

/**
 * What kind of place a {@link Place} is. Countries divide places differently, so the list covers the common
 * levels and {@link #OTHER} covers the rest; nothing forces a particular order of levels.
 */
public enum PlaceType {

    /** A country, kingdom, or empire, such as Greece or the Ottoman Empire. */
    COUNTRY,

    /** A state, province, or territory, such as Illinois or Ontario. */
    STATE,

    /** A large region within a country, such as Southern Aegean. */
    REGION,

    /** A regional unit or prefecture, such as Kyklades. */
    REGIONAL_UNIT,

    /** A county, such as Sangamon County or Sibiu County. */
    COUNTY,

    /** A district within a county or region. */
    DISTRICT,

    /** An island, such as Andros. */
    ISLAND,

    /** A municipality: a local government area that can hold several towns or villages. */
    MUNICIPALITY,

    /** A city. */
    CITY,

    /** A town. */
    TOWN,

    /** A village. */
    VILLAGE,

    /** A church parish, which old records often name instead of a town. */
    PARISH,

    /** Anything the other types don't cover. */
    OTHER

}
