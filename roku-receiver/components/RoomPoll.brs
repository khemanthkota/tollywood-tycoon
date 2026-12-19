sub init()
    m.top.functionName = "poll"
end sub
sub poll()
    transfer = CreateObject("roUrlTransfer")
    port = CreateObject("roMessagePort")
    transfer.setMessagePort(port)
    transfer.setUrl(m.top.url)
    while true
        if transfer.asyncGetToString()
            event = wait(4000, port)
            if type(event) = "roUrlEvent"
                if event.getResponseCode() = 200
                    data = ParseJson(event.getString())
                    if type(data) = "roAssociativeArray" then m.top.snapshot = data
                else
                    m.top.snapshot = {type:"error",message:"Room unavailable. Retrying."}
                end if
            else
                transfer.asyncCancel()
                m.top.snapshot = {type:"error",message:"Host not responding. Retrying."}
            end if
        end if
        sleep(1000)
    end while
end sub
