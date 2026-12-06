DO $seed_chargers$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM chargers) THEN
        -- Recheck after taking the lock so concurrent startups cannot both seed the catalog.
        LOCK TABLE chargers IN SHARE ROW EXCLUSIVE MODE;

        INSERT INTO chargers (name, time_zone)
        SELECT charger.name, 'Europe/London'
        FROM (VALUES ('London'), ('Manchester'), ('Birmingham')) AS charger(name)
        WHERE NOT EXISTS (SELECT 1 FROM chargers);
    END IF;
END;
$seed_chargers$;
