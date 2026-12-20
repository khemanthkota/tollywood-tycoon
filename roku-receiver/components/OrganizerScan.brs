sub init()
    m.top.functionName = "scan"
end sub
sub scan()
    info = CreateObject("roDeviceInfo").GetIPAddrs()
    prefixes = {}
    for each key in info
        ip = info[key]
        parts = ip.split(".")
        if parts.count() = 4
            if parts[0] = "10" or (parts[0] = "192" and parts[1] = "168") or (parts[0] = "172" and val(parts[1]) >= 16 and val(parts[1]) <= 31)
                prefixes[parts[0]+"."+parts[1]+"."+parts[2]] = true
            end if
        end if
    end for
    found = []
    for each prefix in prefixes
        for start = 1 to 254 step 24
            port = CreateObject("roMessagePort")
            pending = {}
            for n = start to start+23
                if n <= 254
                    host = prefix+"."+n.toStr()
                    req = CreateObject("roUrlTransfer")
                    req.setMessagePort(port)
                    req.setUrl("http://"+host+":8080/tv-discovery.json")
                    if req.asyncGetToString()
                        pending[req.getIdentity().toStr()] = {request:req,host:host}
                    end if
                end if
            end for
            clock = CreateObject("roTimespan")
            while pending.count() > 0 and clock.totalMilliseconds() < 700
                event = wait(50,port)
                if type(event) = "roUrlEvent"
                    id = event.getSourceIdentity().toStr()
                    item = pending[id]
                    if item <> invalid
                        if event.getResponseCode() = 200
                            data = ParseJson(event.getString())
                            if type(data) = "roAssociativeArray"
                                if data.service = "cinema-party" and type(data.rooms) = "roArray"
                                    if data.rooms.count() > 0 then found.push(item.host)
                                end if
                            end if
                        end if
                        pending.delete(id)
                    end if
                end if
            end while
            for each id in pending
                pending[id].request.asyncCancel()
            end for
        end for
        exit for
    end for
    m.top.hosts = found
end sub
